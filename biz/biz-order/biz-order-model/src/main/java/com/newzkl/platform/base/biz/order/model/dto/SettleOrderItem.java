package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import lombok.Data;

/**
 * 待结算订单明细 (settle_order_item)
 *
 * @author KC
 */
@Data
public class SettleOrderItem extends BaseDTO {
    /**
     * 所属待结算订单ID
     */
    private Long settleOrderId;
    /**
     * 交易单号 (冗余)
     */
    private String orderNo;
    /**
     * SKU 订单ID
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
     * 应结金额
     */
    private Money settleMoney;
    /**
     * 售后单ID (冲正行; 其它=0)
     */
    private Long refundId;
}
