package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository.cci;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.cci.CciCommissionRecordRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.cci.CciCommissionRecordDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.cci.CciCommissionRecordDO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciCommissionEnteredSumDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciCommissionRecordDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * CCI 分佣记录仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciCommissionRecordRepositoryImpl extends RepositorySupport implements CciCommissionRecordRepository {

    private final CciCommissionRecordDAO cciCommissionRecordDAO;

    @Override
    public int batchCreate(List<CciCommissionRecordDTO> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        List<CciCommissionRecordDO> entityList = TransferUtils.transfers(list, CciCommissionRecordDO.class);
        cciCommissionRecordDAO.insert(entityList);
        return entityList.size();
    }

    @Override
    public List<CciCommissionRecordDTO> listByOrderNo(String orderNo) {
        LambdaQueryWrapper<CciCommissionRecordDO> wrapper = new LambdaQueryWrapper<CciCommissionRecordDO>()
                .eq(CciCommissionRecordDO::getOrderNo, orderNo)
                .orderByAsc(CciCommissionRecordDO::getGeneration);
        List<CciCommissionRecordDO> entityList = cciCommissionRecordDAO.selectList(wrapper);
        return TransferUtils.transfers(entityList, CciCommissionRecordDTO.class);
    }

    @Override
    public int updateState(List<Long> ids, CciActivityEnum.CommissionState state) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        LambdaUpdateWrapper<CciCommissionRecordDO> wrapper = new LambdaUpdateWrapper<CciCommissionRecordDO>()
                .in(CciCommissionRecordDO::getId, ids)
                .set(CciCommissionRecordDO::getState, state);
        return cciCommissionRecordDAO.update(null, wrapper);
    }

    @Override
    public Money sumPendingCommissionBalance(Long accountId) {
        return cciCommissionRecordDAO.sumPendingCommissionBalance(accountId);
    }

    @Override
    public Money sumPendingCommissionCci(Long accountId) {
        return cciCommissionRecordDAO.sumPendingCommissionCci(accountId);
    }

    @Override
    public List<CciCommissionEnteredSumDTO> listEnteredCommissionBalance(List<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return Collections.emptyList();
        }
        return cciCommissionRecordDAO.listEnteredCommissionBalance(accountIds);
    }

    @Override
    public List<CciCommissionEnteredSumDTO> listEnteredCommissionCci(List<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return Collections.emptyList();
        }
        return cciCommissionRecordDAO.listEnteredCommissionCci(accountIds);
    }
}
