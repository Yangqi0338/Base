package com.newzkl.platform.base.common.core.mq.domain.impl;

import com.newzkl.platform.base.common.core.mq.domain.LocalMessageDomain;
import com.newzkl.platform.base.common.core.mq.domain.LocalMessageConsumerRepository;
import com.newzkl.platform.base.common.core.mq.domain.LocalMessageRepository;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageConsumerDTO;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 本地消息领域实现
 *
 * @author sample
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LocalMessageDomainImpl implements LocalMessageDomain {

    private final LocalMessageRepository localMessageRepository;
    private final LocalMessageConsumerRepository localMessageConsumerRepository;

    @Override
    public boolean exists(Long localMessageId) {
        return localMessageRepository.exists(localMessageId);
    }

    @Override
    public boolean claim(Long localMessageId, String consumerGroup) {
        return localMessageConsumerRepository.claim(localMessageId, consumerGroup,
                LocalDateTime.now().minusMinutes(15));
    }

    @Override
    public void consumeSuccess(Long localMessageId, String consumerGroup) {
        LocalMessageConsumerDTO record = localMessageConsumerRepository.get(localMessageId, consumerGroup);
        if (record != null) {
            localMessageConsumerRepository.markSuccess(record.getId());
        }
    }

    @Override
    public void consumeFail(Long localMessageId, String consumerGroup, String errorMsg) {
        LocalMessageConsumerDTO record = localMessageConsumerRepository.get(localMessageId, consumerGroup);
        if (record != null) {
            localMessageConsumerRepository.markFail(record.getId(), errorMsg);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long preSave(LocalMessageDTO dto) {
        return preSave(dto, CommonEnum.YesOrNo.NO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long preSave(LocalMessageDTO dto, CommonEnum.YesOrNo canConsume) {
        dto.setSendState(MQEnum.SendState.WAIT);
        dto.setCanConsume(canConsume);
        dto.setSendCount(0);
        return localMessageRepository.create(dto);
    }

    @Override
    public List<LocalMessageDTO> listBySendState(MQEnum.SendState sendState, int limit) {
        LocalMessageDTO localMessageDTO = new LocalMessageDTO();
        localMessageDTO.setSendState(sendState);
        localMessageDTO.setCanConsume(CommonEnum.YesOrNo.YES);
        return localMessageRepository.list(localMessageDTO, limit);
    }

    /**
     * 更新发送状态
     *
     * <p>独立事务(REQUIRES_NEW): 生产者在事务提交后的 afterCommit 回调中回写发送状态,
     * 此刻原事务资源仍绑定在线程上但已提交不会再提交, 若沿用原事务则本次更新会丢失;
     * 挂起原事务另起新事务才能保证 SUCCESS/WAIT 真正落库。</p>
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void messageSendUpdate(Long id, MQEnum.SendState sendState) {
        localMessageRepository.messageSendUpdate(id, sendState);
    }

    @Override
    public boolean wakeUp(String outKey) {
        return localMessageRepository.setCanConsumeByOutKey(CommonEnum.YesOrNo.YES, outKey);
    }
}
