package com.newzkl.platform.base.biz.store.model.res;


import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 铺货商品详情
 */
@Data
public class DistributionGoodsDetailRes extends BaseRes {
    /**
     * 当前访问者有权查看的商品标签
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<DisplayTagVO> tags = List.of();
    private static final long serialVersionUID = 1L;

    /******************************StoreGoods字段begin******************************************/
    /**
     * 商品id
     */
    private Long goodsId;

    /**
     * 商品ID (存证业务编号, 商品审核通过存证以 spuId 取号)
     */
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    private Long spuId;

    /**
     * 商品编码 (spu.code)
     */
    private String spuCode;

    /**
     * 成交数量
     */
    private Integer dealNum;

    /**
     * skuId
     */
    private Long skuId;

    /**
     * 轮播图 : url字符串 逗号隔开
     */
    private String scrollImg;

    /**
     * 图片
     */
    private String img;

    /**
     * 数据类型 0：商品  1：sku
     */
    private StoreGoodsEnum.Type dataType;

    /**
     * 销售价
     */
    private Money sellPrice;

    /**
     * 销量
     */
    private Integer sellNum;

    /**
     * 门店id
     */
    private Long storeId;

    /**
     * 门店名称
     *
     * @ext 推荐铺货/推荐门店接口
     * 详情接口按装配情况返回
     */
    private String storeName;

    /**
     * 商品状态
     *
     * <p>与列表出参 {@code StoreGoodsRes#state} 同类型, 持枚举值对象; 出参经枚举上的
     * {@code @JsonValue} 序列化为状态码: 0 上架 / 1 下架.</p>
     */
    private StoreGoodsEnum.State goodsState;

    /**
     * 下架子状态
     */
    private StoreGoodsEnum.SubState subState;

    /**
     * 是否允许渠道商上架
     *
     * @return 无子状态或子状态允许上架时返回 true
     */
    public Boolean getCanList() {
        return subState == null || subState.isCanList();
    }

    /**
     * 渠道商id
     */
    private Long channelId;

    /**
     * 供货价
     */
    private Money unitPrice;

    /**
     * 供货价
     */
    private Money supplierPrice;

    /**
     * 商品信息
     */
    private String goodsInfo;

    /**
     * 是否需要更新：0不需要，1需要
     */
    private Integer needUpdate;

    /**
     * 上架时间
     */
    private LocalDateTime upTime;

    /******************************StoreGoods字段end******************************************/


    /******************************ApiSpuVO字段begin******************************************/
    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 商品图片
     */
    private String goodsPicture;

    /**
     * 商品视频路径列表
     */
    private List<String> video;

    /**
     * 冗余: 品牌名称
     */
    private String brandName;

    /**
     * 冗余: 所属平台分类名称完整
     */
    private String categoryName;

    /**
     * 销售属性: 如: 颜色,尺码
     */
    private List<Attribute> saleAttributeList;
    /**
     * 参数属性: 附加的 kv 描述数据
     */
    private List<Attribute> paramAttributeList;

    /**
     * 详情 : 格式为 url字符串, 逗号隔开
     */
    private String detail;
    /**
     * 运费模板id (查询)
     */
    private Long freightTemplateId;
    /**
     * 运费模板名称
     */
    @JsonUnwrapped
    private FreightTemplateInfo freightTemplate;
    /**
     * 发货时效类型 0 三日内 1 大于三日 (查询)
     */
    private SpuEnum.DeliverTimeType deliverTimeType;
    /**
     * 最大发货天数
     */
    private Integer maxDeliverDay;

    /******************************ApiSpuVO字段end******************************************/

    /******************************活动奖励begin******************************************/
    /**
     * CCI 分销活动ID
     *
     * @ext 请求入参原样回显, 便于前端对账; 未传时不回填
     */
    private Long activityId;

    /**
     * CCI 奖励个数
     * @ext 活动专区同口径的第一代奖励配置固定值, 请求带 activityId 且商品可展示时才回填
     */
    private Money cciAmount;

    /**
     * 佣金金额 (金豆余额)
     * @ext 商品销售价 × 第一代奖励配置佣金比例 / 100, 请求带 activityId 且商品可展示时才回填
     */
    private Money commissionAmount;

    /******************************活动奖励end******************************************/

    /**
     * sku详情
     */
    private List<SkuDetail> skuDetailList;

    @Data
    public static class Attribute implements Serializable{
        /**
         * 名称
         */
        private String name;
        /**
         * 值
         */
        private String value;
    }


    @Data
    public static class SkuDetail {
        /**
         * 铺货ID
         */
        private Long distributionId;
        /**
         * SKU_ID
         */
        private Long id;
        /**
         * 图片
         */
        private String img;
        /**
         * 条形码
         */
        private String barCode;
        /**
         * 商品销售属性
         */
        private List<Attribute> saleAttribute;
        /**
         * 重量(千克)
         */
        private Double weight;
        /**
         * 体积(m3)
         */
        private Double volume;
        /**
         * spuId
         */
        private Long spuId;
        /**
         * 市场价
         */
        private Money marketPrice;
        /**
         * 采购价
         */
        private Money salePrice;
        /**
         * 起购数量
         */
        private Integer buyStartQty;

        /**
         * 供货价
         */
        private Money supplyPrice;

        /**
         * 冗余: 建议零售价(to c)
         */
        private Money unitPrice;

    }
}
