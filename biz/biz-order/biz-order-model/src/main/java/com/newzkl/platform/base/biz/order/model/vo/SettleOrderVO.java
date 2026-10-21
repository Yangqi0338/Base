package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 待结算订单
 *
 * @author KC
 */
@Data
public class SettleOrderVO extends BaseRes {
    /**
     * ID
     */
    private Long id;
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 交易单号
     */
    private String orderNo;
    /**
     * 归属结算日
     */
    private LocalDate settleDate;
    /**
     * 结算场景
     *
     * @ext 0 正向 / 1 售后反向
     */
    private Integer settleScene;
    /**
     * 反向关联键 (反向=售后单ID)
     */
    private Long reverseRef;
    /**
     * 供应商结算类型快照
     */
    private Integer settleType;
    /**
     * 最后驱动节点
     */
    private Integer triggerNode;
    /**
     * 结算状态
     *
     * @ext 0 待结算 / 1 已结算 / 2 已撤销
     */
    private Integer settleState;
    /**
     * 结算单ID
     */
    private Long settleRecordId;
    /**
     * 原结算单ID (反向行)
     */
    private Long sourceSettleRecordId;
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
     * 结算时间
     */
    private LocalDateTime settleTime;
}
