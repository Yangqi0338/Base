package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 待结算订单 (settle_order)
 *
 * @author KC
 */
@Data
public class SettleOrder extends BaseDTO {
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 交易单号
     */
    private String orderNo;
    /**
     * 订单主键快照 (供结算明细出参 orderId)
     */
    private Long orderId;
    /**
     * 下单时间快照 (供结算明细出参 createOrderTime)
     */
    private LocalDateTime createOrderTime;
    /**
     * 订单支付完成时间快照
     */
    private LocalDateTime payTime;
    /**
     * 本行归属 SPU (粒度为订单 × SPU × 供应商)
     */
    private Long spuId;
    /**
     * SPU 审核通过时间快照 (GOODS_AUDIT 账期的周期起点)
     */
    private LocalDateTime spuAuditPassTime;
    /**
     * 归属结算日: 本行在哪一天结算 (到期日经供应商账单周期推算)
     */
    private LocalDate settleDate;
    /**
     * 结算场景
     *
     * @ext 0 正向 / 1 售后反向
     */
    private Integer settleScene;
    /**
     * 反向关联键 (反向=售后单ID, 正向=0)
     */
    private Long reverseRef;
    /**
     * 供应商结算类型快照
     *
     * @ext 0 完成即结 / 1 收货即结 / 2 完成后N天
     */
    private Integer settleType;
    /**
     * 最后驱动节点
     */
    private Integer triggerNode;
    /**
     * 是否已结算
     *
     * @ext NO 未结算 / YES 已结算; 容器自发货节点才建, 无撤销态
     */
    private CommonEnum.YesOrNo settled;
    /**
     * 结算单ID
     */
    private Long settleRecordId;
    /**
     * 原结算单ID (反向行)
     */
    private Long sourceSettleRecordId;
    /**
     * 售后单ID (反向行)
     */
    private Long refundId;
    /**
     * 售后状态
     */
    private RefundEnum.State refundState;
    /**
     * 货款金额合计
     */
    private Money goodsAmount;
    /**
     * 运费金额合计
     */
    private Money freightAmount;
    /**
     * 退款/冲正金额合计
     */
    private Money refundAmount;
    /**
     * 应结金额合计
     */
    private Money settleMoney;
    /**
     * 件数合计
     */
    private Integer skuCount;
    /**
     * 备注
     */
    private String remark;
    /**
     * 结算时间 (结算完成时刻)
     */
    private LocalDateTime settleTime;
    /**
     * 计划结算时刻 (非持久化)
     *
     * <p>建行时由到期时刻经供应商账单周期 (或测试环境的账期覆盖时长) 推算得出,
     * {@code settleDate} 即本时刻的日期部分。仅在建行当次传递给结算单, 用作单头的计划结算时刻;
     * 行上不留列, 故从库里读回的行本字段为空。</p>
     */
    private transient LocalDateTime planSettleTime;
    /**
     * 订单明细 (JSON 冗余)
     *
     * <p>商品/运费/冲正明细随待结算订单一起存取, 不再单独查 settle_order_item 表。</p>
     */
    private List<SettleOrderItem> settleOrderItem;
}
