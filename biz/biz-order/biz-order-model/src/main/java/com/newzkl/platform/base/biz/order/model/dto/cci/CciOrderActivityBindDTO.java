package com.newzkl.platform.base.biz.order.model.dto.cci;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单活动数据绑定 DTO
 *
 * <p>订单落库后经 CciActivityApi 端口送活动订单关联表绑定; 组合支付扣款后仅携 cciPayAmount 回补实扣</p>
 *
 * @author noah
 */
@Data
public class CciOrderActivityBindDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 结算节点
     * @ext 落库绑定随快照携带; 组合支付回补时不传
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制项集合
     * @ext 落库绑定随快照携带; 组合支付回补时不传
     */
    private List<CciActivityEnum.RefundFlag> refundLimitList;

    /**
     * CCI 实扣金额
     * @ext 组合支付扣款成功后回补; 落库绑定时未支付不传
     */
    private Money cciPayAmount;

    /**
     * 构建绑定 DTO
     *
     * @param orderId 订单ID
     * @param activityId 活动ID
     * @param settleNode 结算节点, 可空
     * @param refundLimitList 售后限制项集合, 可空
     * @param cciPayAmount CCI 实扣金额, 可空
     * @return 绑定 DTO
     */
    public static CciOrderActivityBindDTO of(Long orderId, Long activityId, CciActivityEnum.SettleNode settleNode,
                                             List<CciActivityEnum.RefundFlag> refundLimitList, Money cciPayAmount) {
        CciOrderActivityBindDTO dto = new CciOrderActivityBindDTO();
        dto.setOrderId(orderId);
        dto.setActivityId(activityId);
        dto.setSettleNode(settleNode);
        dto.setRefundLimitList(refundLimitList);
        dto.setCciPayAmount(cciPayAmount);
        return dto;
    }
}
