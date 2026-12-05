package com.newzkl.platform.base.biz.finance.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.CciIncomeRecordDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * CCI 换算记录 DAO
 *
 * @author noah
 */
@Mapper
public interface CciIncomeRecordDAO extends BaseMapper<CciIncomeRecordDO> {
}
