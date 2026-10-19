package com.newzkl.platform.base.common.core.mq.domain;

import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;

import java.util.List;

/**
 * 本地消息领域端口
 *
 * <p>幂等消费编排入口, 供消费者 / 补偿 Job 调用。</p>
 *
 * @author sample
 */
public interface LocalMessageDomain {

    /**
     * 本地消息是否存在
     *
     * @param localMessageId 本地消息 id
     * @return 是否存在
     */
    boolean exists(Long localMessageId);

    /**
     * 消费组抢占
     *
     * @param localMessageId 本地消息 id
     * @param consumerGroup 消费组
     * @return 是否抢占成功
     */
    boolean claim(Long localMessageId, String consumerGroup);

    /**
     * 消费组成功落库
     *
     * @param localMessageId 本地消息 id
     * @param consumerGroup 消费组
     */
    void consumeSuccess(Long localMessageId, String consumerGroup);

    /**
     * 消费组失败落库
     *
     * @param localMessageId 本地消息 id
     * @param consumerGroup 消费组
     * @param errorMsg       异常信息
     */
    void consumeFail(Long localMessageId, String consumerGroup, String errorMsg);

    /**
     * 创建本地消息(可消费标识固定为 NO, 供延迟/唤醒消息使用)
     *
     * @param localMessage 本地消息 DTO
     * @return 新增记录 id
     */
    Long preSave(LocalMessageDTO localMessage);

    /**
     * 创建本地消息
     *
     * <p>即时消息应传 {@link CommonEnum.YesOrNo#YES}: 允许补偿任务扫描到该行并重发,
     * 避免事务提交后投递失败的消息永久丢失; 延迟/唤醒消息传 NO, 待业务侧
     * {@link #wakeUp(String)} 后再放开消费与重发。</p>
     *
     * @param localMessage 本地消息 DTO
     * @param canConsume   可消费标识
     * @return 新增记录 id
     */
    Long preSave(LocalMessageDTO localMessage, CommonEnum.YesOrNo canConsume);

    /**
     * 拉取指定发送状态的消息列表
     *
     * @param sendState 发送状态
     * @param limit     限量
     * @return 消息列表
     */
    List<LocalMessageDTO> listBySendState(MQEnum.SendState sendState, int limit);

    /**
     * 更新发送状态
     *
     * <p>实现须在独立事务中执行: 生产者在事务提交后的 afterCommit 回调回写状态,
     * 此时原事务已提交且资源仍绑定, 沿用原事务会导致更新丢失。</p>
     *
     * @param id        本地消息 id
     * @param sendState 发送状态
     */
    void messageSendUpdate(Long id, MQEnum.SendState sendState);

    /**
     * 按 outKey 唤醒本地消息: 可消费标识翻为 YES
     *
     * @param outKey 外部唯一键
     * @return 是否唤醒成功
     */
    boolean wakeUp(String outKey);
}
