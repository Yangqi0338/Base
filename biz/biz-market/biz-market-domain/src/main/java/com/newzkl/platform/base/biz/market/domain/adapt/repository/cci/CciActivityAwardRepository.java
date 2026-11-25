package com.newzkl.platform.base.biz.market.domain.adapt.repository.cci;

import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAwardDTO;

import java.util.List;

/**
 * CCI 分销活动奖励配置仓储
 *
 * <p>替换写拆为删+插两个单动作方法, 多表原子写由 domain service 事务编排</p>
 *
 * @author noah
 */
public interface CciActivityAwardRepository {

    /**
     * 查活动奖励配置
     *
     * @param activityId 活动ID
     * @return 奖励配置列表 (按 generation 升序), 无则空列表
     */
    List<CciActivityAwardDTO> listByActivityId(Long activityId);

    /**
     * 删除活动全部奖励配置
     *
     * <p>活动编辑整体替换用, 逻辑删</p>
     *
     * @param activityId 活动ID
     * @return 删除行数
     */
    int deleteByActivityId(Long activityId);

    /**
     * 批量新建奖励配置
     *
     * @param list 奖励配置列表 (activityId 必带)
     * @return 插入行数
     */
    int batchCreate(List<CciActivityAwardDTO> list);
}
