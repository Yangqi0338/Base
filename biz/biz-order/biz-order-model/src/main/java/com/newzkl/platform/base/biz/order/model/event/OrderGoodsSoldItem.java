package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 订单商品售出明细行(SKU 订单行)
 *
 * <p>一行 = 一个 SKU 订单行, 即订单里最小成交单元: 商品(SPU/SKU)、归属供应商、归属渠道商(取订单头)、
 * 数量与各项金额(分)。金额与数量恒为正, 方向由事件语义决定</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderGoodsSoldItem implements Serializable {

    /** SKU 订单行主键 */
    private Long skuOrderId;

    /** SKU 订单号 */
    private String skuOrderNo;

    /** 商品(SPU)主键 */
    private Long spuId;

    /** 商品(SKU)主键 */
    private Long skuId;

    /** 门店侧商品(SPU)主键 */
    private Long storeSpuId;

    /** 门店侧商品(SKU)主键 */
    private Long storeSkuId;

    /** 外部商品(SPU)标识 */
    private String outSpuId;

    /** 外部商品(SKU)标识 */
    private String outSkuId;

    /** 归属供应商账号 */
    private Long supplierId;

    /** 归属门店主键 */
    private Long storeId;

    /** 购买件数 */
    private Integer count;

    /** 已发货件数 */
    private Integer deliverCount;

    /** 售后中件数 */
    private Integer refundingCount;

    /** 已售后件数 */
    private Integer refundedCount;

    /** SKU 订单行状态
     * @ext 取 {@code OrderEnum.State#getCode()}
     */
    private Integer orderState;

    /** 商品渠道类型
     * @ext 取 {@code SpuEnum.ChannelType#getCode()}
     */
    private Integer spuChannelType;

    /** 商品销售类型
     * @ext 取 {@code SpuEnum.SaleType#getCode()}
     */
    private Integer spuSaleType;

    /** 供货单价(分) */
    private Long skuSupplierPriceCent;

    /** 销售单价(分) */
    private Long skuSalePriceCent;

    /** 铺货单价(分) */
    private Long skuStorePriceCent;

    /** 货款额(分)
     * @ext 该行供货方口径金额(供货额)
     */
    private Long supplierAmountCent;

    /** C 端付款金额(分)
     * @ext 该行 C 端成交额口径金额(销售单价 × 件数), 取 sku_order.goods_amount
     */
    private Long goodsAmountCent;

    /** 铺货额(分) */
    private Long storeAmountCent;

    /** 运费(分) */
    private Long freightAmountCent;

    /** 优惠额(分) */
    private Long discountAmountCent;

    /** 行总额(分)
     * @ext 下单流程未赋值(调试确认), 不作为 C 端付款金额口径
     */
    private Long totalAmountCent;

    /** 服务费合计(分) */
    private Long totalServiceChangeCent;

    /** 商品名称 */
    private String spuName;

    /** 商品主图 */
    private String spuImg;

    /** 规格名称 */
    private String skuName;

    /** 规格图 */
    private String skuImg;

    /** 规格销售属性 */
    private String skuSaleAttribute;

    /** 归属市场主键列表
     * @ext 该行商品当前关联的市场快照(多市场全部携带); 未关联市场或反查失败时为空
     */
    private List<Long> marketIdList;
}