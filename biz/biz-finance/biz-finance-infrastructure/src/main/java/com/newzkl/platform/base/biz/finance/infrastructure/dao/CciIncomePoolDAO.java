package com.newzkl.platform.base.biz.finance.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.CciIncomePoolDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * CCI 资金池 DAO
 *
 * @author noah
 */
@Mapper
public interface CciIncomePoolDAO extends BaseMapper<CciIncomePoolDO> {
}
