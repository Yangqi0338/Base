package com.newzkl.platform.base.common.core.mq.infrastructure.utils;

import cn.hutool.core.lang.Opt;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQTransactionProducer;
import com.newzkl.platform.base.common.core.mq.infrastructure.config.MQProperties;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * MQ 消息发送工具(业务侧统一入口)
 *
 * <p>对外保持业务事件发送入口, 内部按当前线程是否处于 Spring 事务路由到不同的生产者:</p>
 * <ul>
 *   <li>事务中 → {@link AbstractMQTransactionProducer}: 只落本地消息并注册提交后投递,
 *       事务回滚则本地消息与 MQ 消息都没有;</li>
 *   <li>事务外 → {@link AbstractMQProducer}: 落本地消息后立即投递。</li>
 * </ul>
 *
 * <p>另提供 {@link #sendDirect(String, Object)} 纯 MQ 通道(UDP 语义): 不落本地消息、不重试、
 * 不做事务延迟, 仅用于可丢失的简单通知。</p>
 *
 * <p>本工具不直接落库、也不手工塞 localMessageId, 统一由生产者处理。</p>
 */
@Slf4j
@Component
public class MQUtil {

    private static AbstractMQProducer producer;
    private static AbstractMQTransactionProducer transactionProducer;

    @Autowired
    private void setProducer(AbstractMQProducer producer) {
        MQUtil.producer = producer;
    }

    @Autowired(required = false)
    private void setTransactionProducer(AbstractMQTransactionProducer transactionProducer) {
        MQUtil.transactionProducer = transactionProducer;
    }

    public static String getDefaultTopic() {
        return MQProperties.topic;
    }

    /**
     * 发送消息(默认 topic)
     *
     * @param tag            消息标签
     * @param messageContent 消息内容对象
     * @return 发送结果(事务内为占位结果)
     */
    public static SendResult send(String tag, Object messageContent) {
        return send(null, tag, null, messageContent);
    }

    /**
     * 发送消息(指定 topic / 本地消息 id)
     *
     * <p>事务内只落库登记、提交后投递; 事务外立即投递。重发场景(localMessageId 非空)不再新建本地消息。</p>
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param localMessageId 本地消息 id(为空则新建)
     * @param messageContent 消息内容对象
     * @return 发送结果(事务内为占位结果)
     */
    public static SendResult send(String topic, String tag, Long localMessageId, Object messageContent) {
        LocalMessageDTO dto = buildDTO(topic, tag, localMessageId, messageContent);
        SendResult sendResult;
        try {
            sendResult = inTransaction() ? transactionProducer.syncSend(dto) : producer.syncSend(dto);
        } catch (Exception e) {
            log.error("消息发送失败.", e);
            return null;
        }
        return sendResult;
    }

    /**
     * 直接发送简单通知(纯 MQ 通道, UDP 语义)
     *
     * <p>不落 local_message、不重试、不做事务延迟、不做消费幂等; 仅用于可丢失的通知类消息。
     * 事务中调用也立即发出, 事务回滚不会撤回。消费端收不到 localMessageId, 按非幂等处理。</p>
     *
     * @param tag            消息标签
     * @param messageContent 消息内容对象
     * @return 是否交给客户端发送(不代表 broker 已收取)
     */
    public static boolean sendDirect(String tag, Object messageContent) {
        return sendDirect(null, tag, messageContent);
    }

    /**
     * 直接发送简单通知(纯 MQ 通道, UDP 语义)
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param messageContent 消息内容对象
     * @return 是否交给客户端发送(不代表 broker 已收取)
     */
    public static boolean sendDirect(String topic, String tag, Object messageContent) {
        LocalMessageDTO dto = buildDTO(topic, tag, null, messageContent, null);
        return producer.sendDirect(dto);
    }

    /**
     * 异步发送消息(按 hashKey 顺序发送)
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param localMessageId 本地消息 id
     * @param messageContent 消息内容对象
     * @param messageClass   消息体类全路径
     * @param hashKey        用于 hash 后选择 queue 的 key
     */
    public static void sendAsync(String topic, String tag, Long localMessageId, Object messageContent, String messageClass, String hashKey) {
        LocalMessageDTO dto = buildDTO(topic, tag, localMessageId, messageContent, messageClass);
        if (inTransaction()) {
            transactionProducer.syncSendOrderly(dto, hashKey);
        } else {
            producer.syncSendOrderly(dto, hashKey);
        }
    }

    /**
     * 异步发送消息(回调)
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param localMessageId 本地消息 id
     * @param messageContent 消息内容对象
     * @param messageClass   消息体类全路径
     * @param callback       发送回调
     * @return 发送结果(事务内为占位结果)
     */
    public static SendResult sendAsync(String topic, String tag, Long localMessageId, Object messageContent, String messageClass, SendCallback callback) {
        LocalMessageDTO dto = buildDTO(topic, tag, localMessageId, messageContent, messageClass);
        if (inTransaction()) {
            transactionProducer.asyncSend(dto, callback);
        } else {
            producer.asyncSend(dto, callback);
        }
        return null;
    }

    public static SendResult sendDelayed(String tag, Object messageContent, int delayTimeLevel) {
        return sendDelayed(null, tag, null, messageContent, delayTimeLevel);
    }

    /**
     * 发送延迟消息（支持延迟级别 1-18）
     *
     * <p>事务内同样只落库登记, 提交后再以原延迟级别投递; 事务外落库后立即投递。</p>
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param localMessageId 本地消息ID
     * @param messageContent 消息内容对象
     * @param delayTimeLevel 延迟级别码（1-18）, 无匹配枚举时原样丢弃
     * @return 发送结果(事务内为占位结果)
     */
    public static SendResult sendDelayed(String topic, String tag, Long localMessageId, Object messageContent, int delayTimeLevel) {
        return sendDelayed(topic, tag, localMessageId, messageContent, MQEnum.DelayTimeLevel.getByLevel(delayTimeLevel));
    }

    /**
     * 发送延迟消息（枚举入口, 推荐）
     *
     * <p>事务内同样只落库登记, 提交后再以原延迟级别投递; 事务外落库后立即投递。</p>
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param localMessageId 本地消息ID
     * @param messageContent 消息内容对象
     * @param delayTimeLevel 延迟级别枚举
     * @return 发送结果(事务内为占位结果)
     */
    public static SendResult sendDelayed(String topic, String tag, Long localMessageId, Object messageContent, MQEnum.DelayTimeLevel delayTimeLevel) {
        if (messageContent == null) {
            log.error("messageContent cannot be null for delayed message");
            return null;
        }
        LocalMessageDTO dto = buildDTO(topic, tag, localMessageId, messageContent);
        dto.setDelayTimeLevel(delayTimeLevel);
        try {
            return inTransaction() ? transactionProducer.syncSend(dto) : producer.syncSend(dto);
        } catch (Exception e) {
            log.error("延迟消息发送失败. topic={}, tag={}, delayLevel={}", topic, tag, delayTimeLevel, e);
            return null;
        }
    }

    /**
     * 组装本地消息 DTO: 消息内容对象序列化为 JSON 字符串, 供生产者统一落库 + 投递。
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param localMessageId 本地消息ID(可为空, 由生产者落库创建)
     * @param messageContent 消息内容对象或 JSON 字符串
     * @return 本地消息 DTO
     */
    private static LocalMessageDTO buildDTO(String topic, String tag, Long localMessageId, Object messageContent) {
        return buildDTO(topic, tag, localMessageId, messageContent, null);
    }

    /**
     * 组装本地消息 DTO(指定 outKey / 消息体类)。
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param localMessageId 本地消息ID(可为空, 由生产者落库创建)
     * @param messageContent 消息内容对象或 JSON 字符串
     * @param messageClass   消息体类全路径(为空时按内容自动推断)
     * @return 本地消息 DTO
     */
    private static LocalMessageDTO buildDTO(String topic, String tag, Long localMessageId, Object messageContent, String messageClass) {
        String content = null;
        String contentClass = messageClass;
        if (messageContent instanceof String) {
            content = (String) messageContent;
        } else if (messageContent != null) {
            content = JSONUtil.toJsonStr(messageContent);
            if (contentClass == null) {
                contentClass = messageContent.getClass().getCanonicalName();
            }
        }
        LocalMessageDTO dto = new LocalMessageDTO();
        dto.setTopic(Opt.ofNullable(topic).orElse(getDefaultTopic()));
        dto.setTag(tag);
        dto.setId(localMessageId);
        dto.setMessageContent(content);
        dto.setMessageClass(contentClass);
        return dto;
    }

    /**
     * 仅落库一条待发送的本地消息(不投递 MQ), 等待业务侧经 {@link #wakeUp(String)} 唤醒后
     * 由 LocalMessageJob 扫描发送。
     *
     * @param topic          消息主题
     * @param tag            消息标签
     * @param outKey         外部唯一键
     * @param messageContent 消息内容对象
     * @return 本地消息 id
     */
    public static Long prepareDelayMessage(String topic, String tag, String outKey, Object messageContent) {
        LocalMessageDTO dto = buildDTO(topic, tag, null, messageContent, null);
        dto.setOutKey(outKey);
        return producer.initMessage(dto);
    }

    /**
     * 唤醒延迟消息: 按 outKey 将可消费标识翻为 YES, 由 LocalMessageJob 扫描发送
     *
     * @param outKey 外部唯一键
     * @return 是否唤醒成功
     */
    public static boolean wakeUp(String outKey) {
        return producer.wakeUp(outKey);
    }

    /**
     * 当前线程是否处于 Spring 事务中(由事务生产者判断)
     *
     * @return 是否处于事务中
     */
    private static boolean inTransaction() {
        return transactionProducer != null && transactionProducer.isInTransaction();
    }
}
