package com.newzkl.platform.base.biz.market.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单活动数据绑定入参
 *
 * <p>订单落库后同事务内把活动相关数据外置到活动订单关联表, 订单表只留 order_category + activity_id 两扩展字段;
 * 同订单已存在记录时幂等不重复插入, 入参 cciPayAmount 非空时补齐更新 (组合支付扣款回补实扣)</p>
 *
 * @author noah
 */
@Data
public class CciOrderActivityBindRpcReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单ID
     * @ext order 主键, 关联表按此与订单关联
     */
    private Long orderId;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 结算节点
     * @ext 分佣触发节点快照, 到达对应节点时发放分佣
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制项集合
     * @ext 活动售后限制勾选项快照, 取消/售后拦截按此判断
     */
    private List<CciActivityEnum.RefundFlag> refundLimitList;

    /**
     * CCI 实扣金额
     * @ext 组合支付时 CCI 科目实扣部分, 退款按此限额
     */
    private Money cciPayAmount;

    /**
     * 构建绑定请求
     *
     * @param orderId 订单ID
     * @param activityId 活动ID
     * @param settleNode 结算节点
     * @param refundLimitList 售后限制项集合
     * @param cciPayAmount CCI 实扣金额
     * @return 绑定请求
     */
    public static CciOrderActivityBindRpcReq of(Long orderId, Long activityId, CciActivityEnum.SettleNode settleNode,
                                                List<CciActivityEnum.RefundFlag> refundLimitList, Money cciPayAmount) {
        CciOrderActivityBindRpcReq req = new CciOrderActivityBindRpcReq();
        req.setOrderId(orderId);
        req.setActivityId(activityId);
        req.setSettleNode(settleNode);
        req.setRefundLimitList(refundLimitList);
        req.setCciPayAmount(cciPayAmount);
        return req;
    }
}
