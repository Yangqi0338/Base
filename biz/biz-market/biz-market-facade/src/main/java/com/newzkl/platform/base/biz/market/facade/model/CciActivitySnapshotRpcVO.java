package com.newzkl.platform.base.biz.market.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * CCI 分销活动快照出参
 *
 * <p>下单校验通过后回传的活动摘要与售后/取消限制, 由订单侧落 settleNode/refundLimitList 快照列;
 * 活动不存在或不可用时 usable=false, 其余字段为空</p>
 *
 * @author noah
 */
@Data
public class CciActivitySnapshotRpcVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 活动当前是否可用
     * @ext 存在且进行中 (或已到开始时间) 且未过结束时间
     */
    private Boolean usable;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 活动编号
     */
    private String activityNo;

    /**
     * 活动名称
     */
    private String activityName;

    /**
     * 结算节点
     * @ext 分佣触发节点, 订单快照落库, 到达对应节点时发放分佣
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制项集合
     * @ext 活动售后限制勾选项, 订单快照按 code list 落库, 取消/售后拦截按此判断
     */
    private List<CciActivityEnum.RefundFlag> refundLimitList;

    /**
     * 命中活动的有效商品铺货行 ID 集
     * @ext 入参 goodsIds 与活动有效商品集的交集, 订单侧据其判断"商品全在活动内"
     */
    private List<Long> validGoodsIds;
}
