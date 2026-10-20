package com.newzkl.platform.base.common.core.mq.infrastructure.producer;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.mq.domain.LocalMessageDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQProducer;
import com.newzkl.platform.base.common.core.mq.infrastructure.config.MQProperties;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MessageBuilder;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.mq.model.exception.MQException;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.MessageQueueSelector;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.selector.SelectMessageQueueByHash;
import org.apache.rocketmq.common.message.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * RocketMQ 消息发送者(纯发送实现, 不含任何事务判断)
 *
 * <p>职责只有三件: 无本地消息 id 时先落一条 {@code local_message}(供消费端幂等门禁与补偿任务使用)、
 * 投递 MQ、回写发送状态(成功 SUCCESS / 失败保留 WAIT 待重发)。</p>
 *
 * <p>事务内不要直接调用本类: 事务中"何时真正投递"属于事务语义, 由
 * {@link AbstractMQTransactionProducer} 负责; 业务侧统一经 {@code MQUtil} 发送,
 * 由其按当前线程是否处于 Spring 事务路由到对应实现。</p>
 */
@Slf4j
@Component
@MQProducer
public class AbstractMQProducer {

    private static final MessageQueueSelector messageQueueSelector = new SelectMessageQueueByHash();

    @Getter
    private DefaultMQProducer producer;

    @Autowired
    private LocalMessageDomain localMessageDomain;

    @Autowired
    public void setProducer(@Qualifier("exposeProducer") DefaultMQProducer producer) {
        this.producer = producer;
    }

    /**
     * 立即同步发送消息(落库 + 投递 + 回写状态)
     *
     * @param dto 本地消息 DTO(含 topic/tag/messageContent/messageClass; id 为空则由本类落库创建)
     * @return 发送结果
     * @throws MQException 消息异常
     */
    public SendResult syncSend(LocalMessageDTO dto) throws MQException {
        return dispatch(dto, preSaveIfAbsent(dto));
    }

    /**
     * 直接发送消息(UDP 语义: 不落本地消息表、不等待 broker 确认、失败只记日志)
     *
     * <p>仅用于可丢失的简单通知。要点:</p>
     * <ul>
     *   <li>不写 {@code local_message}, 失败没有补偿任务兜底;</li>
     *   <li>不走事务延迟, 事务中调用也立即发出, 事务回滚不会撤回;</li>
     *   <li>消息不带 localMessageId 属性, 消费端按"非本地消息通道"处理, 不做幂等去重。</li>
     * </ul>
     *
     * @param dto 消息 DTO(无需 id; delayTimeLevel 可选)
     * @return 是否成功交给客户端发送(false 表示客户端侧抛异常, 不代表 broker 未收到)
     */
    public boolean sendDirect(LocalMessageDTO dto) {
        Message message = buildDirectMessage(dto);
        try {
            producer.sendOneway(message);
            log.debug("send rocketmq message direct (oneway), topic : {}, tag : {}", dto.getTopic(), dto.getTag());
            return true;
        } catch (Exception e) {
            log.error("直发消息失败(按 UDP 语义忽略), topic : {}, tag : {}", dto.getTopic(), dto.getTag(), e);
            return false;
        }
    }

    /**
     * 立即顺序同步发送消息, hashKey 为空时回落普通同步发送
     *
     * @param dto     本地消息 DTO
     * @param hashKey 用于 hash 后选择 queue 的 key
     * @return 发送结果
     * @throws MQException 消息异常
     */
    public SendResult syncSendOrderly(LocalMessageDTO dto, String hashKey) throws MQException {
        if (StrUtil.isEmpty(hashKey)) {
            return syncSend(dto);
        }
        return dispatchOrderly(dto, preSaveIfAbsent(dto), hashKey);
    }

    /**
     * 立即异步发送消息
     *
     * @param dto          本地消息 DTO
     * @param sendCallback 回调
     * @throws MQException 消息异常
     */
    public void asyncSend(LocalMessageDTO dto, SendCallback sendCallback) throws MQException {
        dispatchAsync(dto, preSaveIfAbsent(dto), sendCallback);
    }

    /**
     * 仅落库创建本地消息, 不投递 MQ。
     *
     * <p>供唤醒/延迟消息使用: 先落一条 sendState=WAIT 且 canConsume=NO 的待发送记录,
     * 待业务侧通过 outKey 唤醒后由 {@code LocalMessageJob} 扫描发送。</p>
     *
     * @param dto 本地消息 DTO
     * @return 本地消息 id, 落库失败返回 null
     */
    public Long initMessage(LocalMessageDTO dto) {
        return localMessageDomain.preSave(dto, CommonEnum.YesOrNo.NO);
    }

    /**
     * 按 outKey 唤醒本地消息: 可消费标识翻为 YES, 由 {@code LocalMessageJob} 扫描发送
     *
     * @param outKey 外部唯一键
     * @return 是否唤醒成功
     */
    public boolean wakeUp(String outKey) {
        return localMessageDomain.wakeUp(outKey);
    }

    /**
     * 无本地消息 id 时先落库创建(即时消息允许补偿任务扫描重发)
     *
     * @param dto 本地消息 DTO
     * @return 本地消息 id
     * @throws MQException 落库失败
     */
    Long preSaveIfAbsent(LocalMessageDTO dto) throws MQException {
        if (dto.getId() != null) {
            return dto.getId();
        }
        Long messageId = localMessageDomain.preSave(dto, CommonEnum.YesOrNo.YES);
        if (messageId == null) {
            log.error("本地消息落库失败，取消发送，topic : {}, tag : {}", dto.getTopic(), dto.getTag());
            throw new MQException("本地消息落库失败，取消发送，topic:" + dto.getTopic());
        }
        return messageId;
    }

    /**
     * 真正投递消息并回写发送状态
     *
     * <p>发送失败不置 FAIL: 保留 WAIT 并累加 sendCount, 交由 {@code LocalMessageJob} 重发;
     * 连续失败超过上限才由任务置 FAIL 告警。</p>
     *
     * @param dto       本地消息 DTO
     * @param messageId 本地消息 id
     * @return 发送结果
     * @throws MQException 消息异常
     */
    SendResult dispatch(LocalMessageDTO dto, Long messageId) throws MQException {
        Message message = buildMessage(dto, messageId);
        SendResult sendResult;
        try {
            sendResult = producer.send(message);
            this.doAfterSyncSend(message, sendResult);
            localMessageDomain.messageSendUpdate(messageId, MQEnum.SendState.SUCCESS);
        } catch (Exception e) {
            log.error("消息发送失败，topic : {}, tag : {}, msgId : {}", dto.getTopic(), dto.getTag(), messageId, e);
            markSendRetry(messageId);
            throw new MQException("消息发送失败，topic :" + dto.getTopic() + ",e:" + e.getMessage());
        }
        return sendResult;
    }

    /**
     * 顺序投递消息并回写发送状态
     *
     * @param dto       本地消息 DTO
     * @param messageId 本地消息 id
     * @param hashKey   用于 hash 后选择 queue 的 key
     * @return 发送结果
     * @throws MQException 消息异常
     */
    SendResult dispatchOrderly(LocalMessageDTO dto, Long messageId, String hashKey) throws MQException {
        Message message = buildMessage(dto, messageId);
        SendResult sendResult;
        try {
            sendResult = producer.send(message, messageQueueSelector, hashKey);
            log.debug("send rocketmq message orderly ,messageId : {}", sendResult.getMsgId());
            this.doAfterSyncSend(message, sendResult);
            localMessageDomain.messageSendUpdate(messageId, MQEnum.SendState.SUCCESS);
        } catch (Exception e) {
            log.error("顺序消息发送失败，topic : {}, tag : {}, msgId : {}", dto.getTopic(), dto.getTag(), messageId, e);
            markSendRetry(messageId);
            throw new MQException("顺序消息发送失败，topic :" + dto.getTopic() + ",e:" + e.getMessage());
        }
        return sendResult;
    }

    /**
     * 异步投递消息并在回调中回写发送状态
     *
     * @param dto          本地消息 DTO
     * @param messageId    本地消息 id
     * @param sendCallback 回调
     */
    void dispatchAsync(LocalMessageDTO dto, Long messageId, SendCallback sendCallback) {
        Message message = buildMessage(dto, messageId);
        try {
            producer.send(message, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    sendCallback.onSuccess(sendResult);
                    doAfterSyncSend(message, sendResult);
                    localMessageDomain.messageSendUpdate(messageId, MQEnum.SendState.SUCCESS);
                }

                @Override
                public void onException(Throwable throwable) {
                    markSendRetry(messageId);
                    sendCallback.onException(throwable);
                }
            });
            log.debug("send rocketmq message async");
        } catch (Exception e) {
            log.error("消息发送失败，topic : {}, tag : {}, msgId : {}", dto.getTopic(), dto.getTag(), messageId, e);
            markSendRetry(messageId);
            throw new MQException("消息发送失败，topic :" + dto.getTopic() + ",e:" + e.getMessage());
        }
    }

    /**
     * 重写此方法处理发送后的逻辑
     *
     * @param message    发送消息体
     * @param sendResult 发送结果
     */
    public void doAfterSyncSend(Message message, SendResult sendResult) {
    }

    /**
     * 将本地消息 DTO 转换为 RocketMQ Message, 并把本地消息 id 挂到消息附加属性上
     * (供消费端按 LOCAL_MESSAGE_ID_KEY 做幂等)
     *
     * @param dto       本地消息 DTO
     * @param messageId 本地消息 id
     * @return RocketMQ Message
     */
    public Message buildMessage(LocalMessageDTO dto, Long messageId) {
        Message message = buildDirectMessage(dto);
        message.putUserProperty(MQEnum.LOCAL_MESSAGE_ID_KEY, messageId.toString());
        return message;
    }

    /**
     * 构建不含本地消息 id 属性的消息(直发/纯 MQ 通道使用)
     *
     * @param dto 消息 DTO
     * @return RocketMQ Message
     */
    private Message buildDirectMessage(LocalMessageDTO dto) {
        Message message = buildMessageBody(dto);
        if (dto.getDelayTimeLevel() != null) {
            message.setDelayTimeLevel(dto.getDelayTimeLevel().getLevel());
        }
        return message;
    }

    /**
     * 构建消息体
     *
     * <p>有 messageClass 且消息体为 JSON 时反序列化为对象再投递; 消息体为 JSON 但缺少
     * messageClass 时(重发场景)直接投递原始 JSON, 避免 Class.forName(null) 抛错;
     * 非 JSON 消息体保持原编码方式</p>
     *
     * @param dto 本地消息 DTO
     * @return RocketMQ Message(不含本地消息 id 属性)
     */
    private Message buildMessageBody(LocalMessageDTO dto) {
        String content = dto.getMessageContent();
        if (!JSONUtil.isTypeJSON(content)) {
            return MessageBuilder.of(content)
                    .topic(dto.getTopic())
                    .tag(dto.getTag())
                    .build();
        }
        if (dto.getMessageClass() != null) {
            try {
                Object messageEvent = JSONUtil.toBean(content, Class.forName(dto.getMessageClass()));
                return MessageBuilder.of(messageEvent)
                        .topic(dto.getTopic())
                        .tag(dto.getTag())
                        .build();
            } catch (ClassNotFoundException e) {
                log.error("消息内容反序列化失败, messageClass : {}", dto.getMessageClass(), e);
                throw new MQException("消息内容反序列化失败, messageClass:" + dto.getMessageClass());
            }
        }
        return MessageBuilder.raw(dto.getTopic(), dto.getTag(), content);
    }

    /**
     * 回写"待重发": 保留 WAIT 状态并累加发送次数, 使补偿任务可以继续扫描重发
     *
     * @param messageId 本地消息 id
     */
    private void markSendRetry(Long messageId) {
        try {
            localMessageDomain.messageSendUpdate(messageId, MQEnum.SendState.WAIT);
        } catch (Exception e) {
            log.error("回写消息待重发状态失败, id : {}", messageId, e);
        }
    }
}
