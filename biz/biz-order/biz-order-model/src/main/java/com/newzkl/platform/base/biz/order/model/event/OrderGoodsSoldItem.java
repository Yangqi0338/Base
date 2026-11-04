package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 订单商品售出明细行(SKU 订单行)
 *
 * <p>一行 = 一个 SKU 订单行, 即订单里最小成交单元: 商品(SPU/SKU)、归属供应商、归属渠道商(取订单头)、
 * 数量与各项金额。金额与数量恒为正, 方向由事件语义决定</p>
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

    /** 品牌主键(成交时快照) */
    private Long brandId;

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
     */
    private OrderEnum.State orderState;

    /** 商品渠道类型
     */
    private SpuEnum.ChannelType spuChannelType;

    /** 供货单价 */
    private Money skuSupplierPrice;

    /** 销售单价 */
    private Money skuSalePrice;

    /** 铺货单价 */
    private Money skuStorePrice;

    /** 货款额
     * @ext 该行供货方口径金额(供货额)
     */
    private Money supplierAmount;

    /** C 端付款金额
     * @ext 该行 C 端成交额口径金额(销售单价 × 件数), 取 sku_order.goods_amount
     */
    private Money goodsAmount;

    /** 铺货额 */
    private Money storeAmount;

    /** 运费 */
    private Money freightAmount;

    /** 优惠额 */
    private Money discountAmount;

    /** 行总额
     * @ext 下单流程未赋值(调试确认), 不作为 C 端付款金额口径
     */
    private Money totalAmount;

    /** 服务费合计 */
    private Money totalServiceChange;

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
