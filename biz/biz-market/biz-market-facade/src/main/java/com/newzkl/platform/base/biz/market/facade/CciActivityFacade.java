package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;

/**
 * CCI 分销活动对外契约
 *
 * <p>供订单等服务域下单时校验活动可用性并取活动摘要快照 (售后/取消限制、活动内有效商品集)</p>
 *
 * @author noah
 */
public interface CciActivityFacade {

    /**
     * 下单校验并取活动快照
     *
     * <p>活动不存在或当前不可用时 usable=false, 其余字段为空, 不抛异常;
     * validSpuIds 为入参 spuIds 与活动有效商品集的交集, 订单侧据其判断商品是否全在活动内</p>
     *
     * @param query 下单校验入参 (活动ID + 订单商品 SPU 集)
     * @return 活动快照
     */
    CciActivitySnapshotRpcVO checkAndSnapshot(CciOrderCheckRpcQuery query);
}
