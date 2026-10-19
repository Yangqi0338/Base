package com.newzkl.platform.base.common.core.mq.infrastructure.job;

import com.newzkl.platform.base.common.core.mq.domain.LocalMessageDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 本地消息扫描发送 / 失败重发定时任务
 *
 * <p>移植自模板 {@code LocalMessageJob}; 基于 Base core-rocketmq {@code MQUtil} 重发。</p>
 *
 * @author fang
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class LocalMessageJob {

    /**
     * 单批扫描量
     */
    private static final int BATCH_SIZE = 100;

    /**
     * 单条消息最大重发次数, 超过则置 FAIL 交人工处理
     */
    private static final int MAX_SEND_COUNT = 16;

    private final LocalMessageDomain localMessageDomain;

    /**
     * 扫描发送 WAIT 状态本地消息
     */
    @XxlJob("sendMessage")
    public void sendMessage() {
        List<LocalMessageDTO> list = localMessageDomain.listBySendState(MQEnum.SendState.WAIT, BATCH_SIZE);
        int success = 0;
        int failed = 0;
        for (LocalMessageDTO m : list) {
            if (!m.canRetry(MAX_SEND_COUNT)) {
                // 重发次数超限: 置 FAIL 死态并打错误日志(告警), 避免无限重试
                localMessageDomain.messageSendUpdate(m.getId(), MQEnum.SendState.FAIL);
                log.error("本地消息重发次数超限, 置失败待人工处理, id : {}, topic : {}, tag : {}, sendCount : {}",
                        m.getId(), m.getTopic(), m.getTag(), m.getSendCount());
                failed++;
                continue;
            }
            if (resend(m)) {
                success++;
            }
        }
        log.info("sendMessage 完成 total={} success={} failed={}", list.size(), success, failed);
    }

    /**
     * 重发单条本地消息, 由生产者内部复用本地消息 id 落库并回写发送状态
     *
     * @param m 本地消息
     * @return 是否发送成功
     */
    private boolean resend(LocalMessageDTO m) {
        try {
            // 延迟消息必须按原延迟级别重发, 否则会立即投递导致下游提前执行
            SendResult sendResult = m.getDelayTimeLevel() == null
                    ? MQUtil.send(m.getTopic(), m.getTag(), m.getId(), m.getMessageContent())
                    : MQUtil.sendDelayed(m.getTopic(), m.getTag(), m.getId(), m.getMessageContent(), m.getDelayTimeLevel());
            return sendResult != null;
        } catch (Exception e) {
            log.error("重发本地消息失败, id : {}, tag : {}", m.getId(), m.getTag(), e);
            return false;
        }
    }
}
