package com.newzkl.platform.base.biz.order.model.dto.cci;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 活动订单关联数据 DTO
 *
 * <p>守卫 (取消/售后) 与分佣记录读源: 原订单表快照列 (settle_node/refund_limit_list/cci_pay_amount) 迁出后的读取载体;
 * 无关联记录的订单为普通单</p>
 *
 * @author noah
 */
@Data
public class CciOrderActivityDTO implements Serializable {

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
     * @ext 分佣触发节点快照
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * 售后限制项集合
     * @ext 取消/售后拦截判断依据
     */
    private List<CciActivityEnum.RefundFlag> refundLimitList;

    /**
     * CCI 实扣金额
     * @ext 组合支付时 CCI 科目实扣部分, 退款按此限额
     */
    private Money cciPayAmount;
}
