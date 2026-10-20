package com.newzkl.platform.base.common.core.mq.infrastructure.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.newzkl.platform.base.common.core.mq.domain.LocalMessageConsumerRepository;
import com.newzkl.platform.base.common.core.mq.infrastructure.dao.LocalMessageConsumerDAO;
import com.newzkl.platform.base.common.core.mq.infrastructure.entity.LocalMessageConsumerDO;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageConsumerDTO;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.mq.model.query.LocalMessageConsumerQuery;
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
public class LocalMessageConsumerRepositoryImpl extends RepositorySupport implements LocalMessageConsumerRepository {

    private final LocalMessageConsumerDAO localMessageConsumerDAO;

    @Override
    public LocalMessageConsumerDTO get(Long localMessageId, String consumerGroup) {
        LocalMessageConsumerQuery query = new LocalMessageConsumerQuery();
        query.setLocalMessageId(localMessageId);
        query.setConsumerGroup(consumerGroup);
        LocalMessageConsumerDO data = getOne(localMessageConsumerDAO,
                localMessageConsumerDAO.getLw(query));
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
        LocalMessageConsumerQuery query = new LocalMessageConsumerQuery();
        query.setId(id);
        query.setStaleBefore(staleBefore);
        BaseLambdaUpdateWrapper<LocalMessageConsumerDO> lw = localMessageConsumerDAO
                .getLw(query).toUpdate();
        lw.set(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.PROCESSING)
                .set(LocalMessageConsumerDO::getConsumeTime, LocalDateTime.now());
        return localMessageConsumerDAO.update(lw) > 0;
    }

    @Override
    public boolean markSuccess(Long id) {
        LocalMessageConsumerQuery query = new LocalMessageConsumerQuery();
        query.setId(id);
        query.setConsumeState(MQEnum.ConsumeState.PROCESSING);
        BaseLambdaUpdateWrapper<LocalMessageConsumerDO> lw = localMessageConsumerDAO
                .getLw(query).toUpdate();
        lw.set(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.SUCCESS)
                .set(LocalMessageConsumerDO::getConsumeTime, LocalDateTime.now());
        return localMessageConsumerDAO.update(lw) > 0;
    }

    @Override
    public boolean markFail(Long id, String errorMsg) {
        LocalMessageConsumerQuery query = new LocalMessageConsumerQuery();
        query.setId(id);
        query.setConsumeState(MQEnum.ConsumeState.PROCESSING);
        BaseLambdaUpdateWrapper<LocalMessageConsumerDO> lw = localMessageConsumerDAO
                .getLw(query).toUpdate();
        lw.set(LocalMessageConsumerDO::getConsumeState, MQEnum.ConsumeState.FAIL)
                .set(LocalMessageConsumerDO::getConsumeTime, LocalDateTime.now())
                .set(LocalMessageConsumerDO::getConsumeErrorMsg, errorMsg);
        lw.setIncrBy(LocalMessageConsumerDO::getConsumeErrorCount, 1);
        return localMessageConsumerDAO.update(lw) > 0;
    }
}
