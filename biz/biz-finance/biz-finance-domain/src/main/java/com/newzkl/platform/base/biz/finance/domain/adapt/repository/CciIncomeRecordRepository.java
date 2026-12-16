package com.newzkl.platform.base.biz.finance.domain.adapt.repository;

import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomeRecordDTO;

/**
 * CCI 换算记录仓储
 *
 * <p>按业务记录号唯一留痕, 承担换算幂等查询</p>
 *
 * @author noah
 */
public interface CciIncomeRecordRepository {

    /**
     * 按记录号查询换算记录
     *
     * @param recordNo 业务幂等记录号
     * @return 换算记录, 未命中返回 null
     */
    CciIncomeRecordDTO getByRecordNo(String recordNo);

    /**
     * 新增换算记录
     *
     * @param record 换算记录
     */
    void save(CciIncomeRecordDTO record);
}
