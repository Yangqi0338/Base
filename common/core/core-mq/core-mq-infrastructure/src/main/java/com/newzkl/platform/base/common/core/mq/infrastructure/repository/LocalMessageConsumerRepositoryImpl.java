package com.newzkl.platform.base.common.core.mq.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.mq.domain.LocalMessageConsumerRepository;
import com.newzkl.platform.base.common.core.mq.infrastructure.dao.LocalMessageConsumerDAO;
import com.newzkl.platform.base.common.core.mq.infrastructure.entity.LocalMessageConsumerDO;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageConsumerDTO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

/**
 * 本地消息消费组记录仓储实现
 */
@Repository
@RequiredArgsConstructor
public class LocalMessageConsumerRepositoryImpl implements LocalMessageConsumerRepository {

    private final LocalMessageConsumerDAO localMessageConsumerDAO;

    @Override
    public LocalMessageConsumerDTO get(Long localMessageId, String consumerGroup) {
        LocalMessageConsumerDO data = localMessageConsumerDAO.selectOne(new LambdaQueryWrapper<LocalMessageConsumerDO>()
                .eq(LocalMessageConsumerDO::getLocalMessageId, localMessageId)
                .eq(LocalMessageConsumerDO::getConsumerGroup, consumerGroup));
        return TransferUtils.transfer(data, LocalMessageConsumerDTO.class);
    }

    private LocalMessageConsumerDTO create(Long localMessageId, String consumerGroup) {
        LocalMessageConsumerDO data = new LocalMessageConsumerDO();
        data.setLocalMessageId(localMessageId);
        data.setConsumerGroup(consumerGroup);
        data.setConsumeState(MQEnum.ConsumeState.WAIT);
        data.setConsumeErrorCount(0);
        localMessageConsumerDAO.insert(data);
        return TransferUtils.transfer(data, LocalMessageConsumerDTO.class);
    }

    @Override
    public boolean claim(Long localMessageId, String consumerGroup, LocalDateTime staleBefore) {
        LocalMessageConsumerDTO record = get(localMessageId, consumerGroup);
        if (record == null) {
            try {
                record = create(localMessageId, consumerGroup);
            } catch (DuplicateKeyException duplicateKeyException) {
                record = get(localMessageId, consumerGroup);
            }
        }
        if (record == null || MQEnum.ConsumeState.SUCCESS == record.getConsumeState()) {
            return false;
        }
        return claimState(record.getId(), staleBefore);
    }

    private boolean claimState(Long id, LocalDateTime staleBefore) {
        LambdaUpdateWrapper<LocalMessageConsumerDO> wrapper = new BaseLambdaUpdateWrapper<LocalMessageConsumerDO>()
                .set(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.PROCESSING)
                .set(LocalMessageConsumerDO::getConsumeTime, LocalDateTime.now())
                .eq(LocalMessageConsumerDO::getId, id)
                .and(condition -> condition
                        .eq(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.WAIT)
                        .or(or -> or.eq(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.FAIL))
                        .or(or -> or.eq(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.PROCESSING)
                                .lt(LocalMessageConsumerDO::getConsumeTime, staleBefore)));
        return localMessageConsumerDAO.update(wrapper) > 0;
    }

    @Override
    public boolean markSuccess(Long id) {
        return localMessageConsumerDAO.update(new BaseLambdaUpdateWrapper<LocalMessageConsumerDO>()
                .set(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.SUCCESS)
                .set(LocalMessageConsumerDO::getConsumeTime, LocalDateTime.now())
                .eq(LocalMessageConsumerDO::getId, id)
                .eq(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.PROCESSING)) > 0;
    }

    @Override
    public boolean markFail(Long id, String errorMsg) {
        return localMessageConsumerDAO.update(new BaseLambdaUpdateWrapper<LocalMessageConsumerDO>()
                .set(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.FAIL)
                .set(LocalMessageConsumerDO::getConsumeTime, LocalDateTime.now())
                .set(LocalMessageConsumerDO::getConsumeErrorMsg, errorMsg)
                .setIncrBy(LocalMessageConsumerDO::getConsumeErrorCount, 1)
                .eq(LocalMessageConsumerDO::getId, id)
                .eq(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.PROCESSING)) > 0;
    }
}
