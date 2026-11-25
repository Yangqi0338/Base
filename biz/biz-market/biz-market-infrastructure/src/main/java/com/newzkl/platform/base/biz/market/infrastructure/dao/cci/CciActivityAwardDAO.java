package com.newzkl.platform.base.biz.market.infrastructure.dao.cci;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.market.infrastructure.entity.cci.CciActivityAwardDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * CCI 分销活动奖励配置 DAO
 *
 * <p>查询固定按 activityId 维度, 无独立 Query 对象</p>
 *
 * @author noah
 */
@Mapper
public interface CciActivityAwardDAO extends BaseMapper<CciActivityAwardDO> {
}
