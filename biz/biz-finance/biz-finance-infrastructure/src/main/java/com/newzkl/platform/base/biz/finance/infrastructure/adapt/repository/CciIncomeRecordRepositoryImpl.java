package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.CciIncomeRecordRepository;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.CciIncomeRecordDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.CciIncomeRecordDO;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomeRecordDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * CCI 换算记录仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciIncomeRecordRepositoryImpl implements CciIncomeRecordRepository {

    private final CciIncomeRecordDAO cciIncomeRecordDAO;

    /**
     * 按记录号查询换算记录
     *
     * @param recordNo 业务幂等记录号
     * @return 换算记录, 未命中返回 null
     */
    @Override
    public CciIncomeRecordDTO getByRecordNo(String recordNo) {
        CciIncomeRecordDO entity = cciIncomeRecordDAO.selectOne(new LambdaQueryWrapper<CciIncomeRecordDO>()
                .eq(CciIncomeRecordDO::getRecordNo, recordNo)
                .last("LIMIT 1"));
        return entity == null ? null : TransferUtils.transfer(entity, CciIncomeRecordDTO.class);
    }

    /**
     * 新增换算记录
     *
     * @param record 换算记录
     */
    @Override
    public void save(CciIncomeRecordDTO record) {
        cciIncomeRecordDAO.insert(TransferUtils.transfer(record, CciIncomeRecordDO.class));
    }
}
