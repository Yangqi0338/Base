package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 铺货详情VO（三表联查结果）
 * @author yourname
 */
@Data
public class StoreGoodsDetailRpcVO extends BaseInfo {
    /** 铺货表SPU ID */
    private Long goodsId;
    /** spu.id */
    private Long spuId;
    /** spu.code */
    private String spuCode;
    /** sku.id */
    private Long skuId;
    /** 市场id 0：自营 >0：市场id */
    private Long marketId;
    /** 数据类型 0：商品  1：sku */
    private StoreGoodsEnum.Type dataType;
    /** 销售价 */
    private Money sellPrice;
    /** 销量 */
    private Integer sellNum;
    /** 门店id */
    private Long storeId;
    /** 商品状态 0:上架 1:下架 */
    private StoreGoodsEnum.State state;
    /** 下架子状态 */
    private StoreGoodsEnum.SubState subState;

    /**
     * 是否允许渠道商上架
     *
     * @return 无子状态或子状态允许上架时返回 true
     */
    public Boolean getCanList() {
        return subState == null || subState.isCanList();
    }
    /** 渠道商id */
    private Long channelId;
    /** 零售价（铺货表） */
    private Money unitPrice;
    /** 供货价（铺货表） */
    private Money supplierPrice;
    /** 来源 */
    private StoreGoodsEnum.Source source;
    /** 拓展信息 */
    private String expand;

    /** sku.img */
    private String skuImg;
    /** sku.bar_code */
    private String barCode;
    /** sku.name */
    private String skuName;
    /** sku.weight */
    private BigDecimal weight;
    /** sku.volume */
    private BigDecimal volume;
    /** sku.supply_price */
    private Money skuSupplyPrice;
    /** sku.out_sku_id */
    private String outSkuId;
    /** sku.buy_start_qty */
    private Integer buyStartQty;
    /** sku.unit_price */
    private Money skuUnitPrice;
    /** 销售属性 (展示用拼接串, 格式 name:value, name:value) */
    private String saleAttribute;

    /**
     * 销售属性 JSON 数组串
     *
     * <p>订单侧销售属性使用本字段承载 JSON 数组串</p>
     */
    private String saleAttributeJson;

    /** spu.account_id 供应商id */
    private Long supplierId;
    /** spu.freight_template_id */
    private Long freightTemplateId;
    /** spu.state */
    private SpuEnum.State spuState;
    /** spu.img */
    private String spuImg;
    /** spu.name */
    private String spuName;
    /** spu.out_spu_id */
    private String outSpuId;

    /** 直接供货平台，区别于 SKU 的价格渠道。 */
    private PlatformTypeEnum platformType;
    /** spu.channel_type */
    private SpuEnum.ChannelType channelType;
    /** spu.supply_price */
    private Money spuSupplyPrice;

    /** 上架时间 (铺货行 up_time, queryDistributions 出参同款) */
    private LocalDateTime upTime;

    /** 品牌ID (SPU) */
    private Long brandId;

    /** 品牌名称 (SPU) */
    private String brandName;

    /** 分类ID (SPU) */
    private Long categoryId;

    /** 分类名称 (SPU) */
    private String categoryName;

    /** 购买数量 */
    private Integer bugNum;
}
