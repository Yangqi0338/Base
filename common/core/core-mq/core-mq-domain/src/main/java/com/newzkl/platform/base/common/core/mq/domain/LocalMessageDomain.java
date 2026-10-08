package com.newzkl.platform.base.common.core.mq.domain;

import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;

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
     * 创建本地消息
     *
     * @param localMessage 本地消息 DTO
     * @return 新增记录 id
     */
    Long preSave(LocalMessageDTO localMessage);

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
     * @param id        本地消息 id
     * @param sendState 发送状态 code
     * @param sendTime  发送时间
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
