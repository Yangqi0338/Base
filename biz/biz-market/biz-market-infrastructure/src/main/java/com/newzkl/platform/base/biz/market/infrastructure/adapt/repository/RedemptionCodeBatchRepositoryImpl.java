package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.RedemptionCodeBatchRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.RedemptionCodeBatchDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.RedemptionCodeBatchDO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeBatchDTO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeBatchQuery;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 兑换码批次仓储实现
 */
@Repository
@RequiredArgsConstructor
public class RedemptionCodeBatchRepositoryImpl extends RepositorySupport
        implements RedemptionCodeBatchRepository {

    private final RedemptionCodeBatchDAO redemptionCodeBatchDAO;

    @Override
    public Long create(RedemptionCodeBatchDTO batch) {
        RedemptionCodeBatchDO entity = TransferUtils.transfer(batch, RedemptionCodeBatchDO::new);
        redemptionCodeBatchDAO.insert(entity);
        return entity.getId();
    }

    @Override
    public int updateState(Long id, RedemptionCodeEnum.BatchState from, RedemptionCodeEnum.BatchState to) {
        return redemptionCodeBatchDAO.updateState(id, from, to);
    }

    @Override
    public RedemptionCodeBatchDTO detail(Long id) {
        RedemptionCodeBatchDO entity = redemptionCodeBatchDAO.selectById(id);
        return TransferUtils.transfer(entity, RedemptionCodeBatchDTO.class);
    }

    @Override
    public Page<RedemptionCodeBatchDTO> page(RedemptionCodeBatchQuery req) {
        Page<RedemptionCodeBatchDO> page = redemptionCodeBatchDAO.selectPage(RepositorySupport.page(req),
                redemptionCodeBatchDAO.getLw(req));
        return TransferUtils.transferPage(page, RedemptionCodeBatchDTO.class);
    }

    @Override
    public List<RedemptionCodeBatchDTO> listActiveEndedBefore(LocalDateTime now) {
        LambdaQueryWrapper<RedemptionCodeBatchDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(RedemptionCodeBatchDO::getState, RedemptionCodeEnum.BatchState.ACTIVE)
                .lt(RedemptionCodeBatchDO::getEndTime, now)
                .orderByAsc(RedemptionCodeBatchDO::getId);
        return TransferUtils.transfers(redemptionCodeBatchDAO.selectList(wrapper), RedemptionCodeBatchDTO.class);
    }
}
