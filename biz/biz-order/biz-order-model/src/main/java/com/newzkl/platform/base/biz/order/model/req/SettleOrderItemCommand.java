package com.newzkl.platform.base.biz.order.model.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import lombok.Data;

/**
 * 待结算订单明细入参
 *
 * @author KC
 */
@Data
public class SettleOrderItemCommand {

    /**
     * 供应商ID
     *
     * <p>settle_order 分组键之一 (订单 × SPU × 供应商): 同一订单含多供应商时,
     * 各供应商按自己的账期配置独立建行并推算结算日。取自 {@code skuOrder.supplierId}。</p>
     */
    private Long supplierId;
    /**
     * SKU 订单ID (运费行=0)
     */
    private Long skuOrderId;
    /**
     * SKU 订单业务号
     */
    private String skuOrderNo;
    /**
     * SPU_ID
     */
    private Long spuId;
    /**
     * SKU_ID
     */
    private Long skuId;
    /**
     * SPU 名称快照
     */
    private String spuName;
    /**
     * SKU 名称快照
     */
    private String skuName;
    /**
     * SKU 规格属性快照
     */
    private String skuAttr;
    /**
     * SPU 图片快照
     */
    private String spuImg;
    /**
     * 明细来源
     *
     * @ext 0 商品 / 1 运费 / 2 售后冲正
     */
    private SettleEnum.ItemSource itemSource;
    /**
     * 件数
     */
    private Integer skuCount;
    /**
     * 采购单价 (供货价快照)
     */
    private Money unitPrice;
    /**
     * 货款金额
     */
    private Money goodsAmount;
    /**
     * 运费金额
     */
    private Money freightAmount;
    /**
     * 售后冲正金额 (正数)
     */
    private Money refundAmount;
    /**
     * 应结金额 (空则由域内按来源计算)
     */
    private Money settleMoney;
    /**
     * 售后单ID (冲正行)
     */
    private Long refundId;
}
