package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 待结算订单信息表 (结算类型明细出参)
 *
 * 
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SettleOrderWaitVO extends BaseRes {

    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 订单主键 (旧 spu_order 主键位, Base 无该表故以 order 主键承载)
     */
    private Long spuOrderId;
    /**
     * sku订单ID
     */
    private Long skuOrderId;
    /**
     * 类型 0 商品 1 运费 2 售后冲正
     */
    private Integer type;
    /**
     * 订单结算金额 (分)
     */
    private Long orderMoney;
    /**
     * SPU_ID
     */
    private Long spuId;
    /**
     * SKU_ID
     */
    private Long skuId;
    /**
     * sku数量
     */
    private Integer skuCount;
    /**
     * 结算状态
     */
    private Integer settleState;
    /**
     * 结算时间
     */
    private LocalDateTime settleTime;
    /**
     * SPU 主图快照
     */
    private String spuImg;
    /**
     * SPU 名称快照
     */
    private String spuName;
    /**
     * SKU 规格属性快照 (JSON, 前端 toSkuText 解析)
     */
    private String skuName;
    /**
     * 售后状态
     */
    private Integer refundState;
    /**
     * 售后单ID
     */
    private Long refundId;
    /**
     * 下单时间 (快照)
     */
    private LocalDateTime createOrderTime;
}
