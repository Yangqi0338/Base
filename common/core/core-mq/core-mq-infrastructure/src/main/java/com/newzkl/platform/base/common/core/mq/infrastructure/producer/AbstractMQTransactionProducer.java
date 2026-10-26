package com.newzkl.platform.base.common.core.mq.infrastructure.producer;

import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.exception.MQException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 事务消息发送编排
 *
 * <p>事务内登记、提交后投递。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AbstractMQTransactionProducer {

    /**
     * 实际投递者(纯发送实现)
     */
    private final AbstractMQProducer producer;

    /**
     * 当前线程是否处于 Spring 事务中
     *
     * @return 是否处于事务中
     */
    public boolean isInTransaction() {
        return TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive();
    }

    /**
     * 事务内同步发送: 登记后, 待事务提交成功再投递
     *
     * @param dto 本地消息 DTO
     * @return 发送结果(事务内为占位结果, 真实结果在提交后产生)
     * @throws MQException 登记失败
     */
    public SendResult syncSend(LocalMessageDTO dto) throws MQException {
        Long messageId = producer.preSaveIfAbsent(dto);
        if (!isInTransaction()) {
            return producer.dispatch(dto, messageId);
        }
        registerAfterCommit(() -> producer.dispatch(dto, messageId));
        return new SendResult();
    }

    /**
     * 事务内顺序同步发送: 登记后, 待事务提交成功再按 hashKey 投递
     *
     * @param dto     本地消息 DTO
     * @param hashKey 顺序 key
     * @return 发送结果(事务内为占位结果)
     * @throws MQException 登记失败
     */
    public SendResult syncSendOrderly(LocalMessageDTO dto, String hashKey) throws MQException {
        Long messageId = producer.preSaveIfAbsent(dto);
        if (!isInTransaction()) {
            return producer.dispatchOrderly(dto, messageId, hashKey);
        }
        registerAfterCommit(() -> producer.dispatchOrderly(dto, messageId, hashKey));
        return new SendResult();
    }

    /**
     * 事务内异步发送: 落库登记后, 待事务提交成功再投递
     *
     * @param dto          本地消息 DTO
     * @param sendCallback 回调
     * @throws MQException 落库失败
     */
    public void asyncSend(LocalMessageDTO dto, SendCallback sendCallback) throws MQException {
        Long messageId = producer.preSaveIfAbsent(dto);
        if (!isInTransaction()) {
            producer.dispatchAsync(dto, messageId, sendCallback);
            return;
        }
        registerAfterCommit(() -> producer.dispatchAsync(dto, messageId, sendCallback));
    }

    /**
     * 注册"事务提交后投递"动作
     *
     * <p>仅当事务真正提交成功才执行; 事务回滚则不投递, 本地消息行随事务一并回滚。
     * 投递失败已由 {@link AbstractMQProducer} 内部回写 WAIT 并记录日志, 此处只兜底异常,
     * 不阻断已提交的业务。</p>
     *
     * @param dispatchAction 投递动作
     */
    private void registerAfterCommit(Runnable dispatchAction) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    dispatchAction.run();
                } catch (Exception e) {
                    log.error("事务提交后投递MQ异常, 本地消息保留 WAIT 待补偿任务重发", e);
                }
            }
        });
    }
}
