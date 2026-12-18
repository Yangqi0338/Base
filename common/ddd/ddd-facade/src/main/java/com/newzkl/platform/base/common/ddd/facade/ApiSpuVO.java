package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品spu信息
 *
 * @author wqm
 * @since 2023年04月27日 14:58:00
 */
@Data
public class ApiSpuVO implements Serializable {
    /**
     * 是否授权商品：false=普通/自有商品，true=授权市场分发的其他渠道商品
     *
     * <p>同一商品同时属于自有和授权时按普通商品处理。</p>
     */
    private Boolean authorized = Boolean.FALSE;

    /**
     * 当前访问者有权查看的商品标签
     */
    private List<DisplayTagVO> tags = List.of();
    /**
     * SPU_ID
     */
    @NotNull
    private Long id;

    /**
     * 成交数量
     */
    private Integer dealNum;

    /**
     * 编码
     */
    private String code;
    /**
     * 商品名称
     */
    @NotNull
    private String name;
    /**
     * 标题
     */
    private String title;
    /**
     * 轮播图 : url字符串 逗号隔开
     */
    private String scrollImg;
    /**
     * 图片
     */
    @NotNull
    private String img;
    /**
     * 视频
     */
    private List<String> video;
    /**
     * 详情 : 格式为 url字符串, 逗号隔开
     */
    private String detail;
    /**
     * 所属平台分类
     */
    @NotNull
    private Long categoryId;
    /**
     * 所属平台分类名称
     */
    @NotNull
    private String categoryName;
    /**
     * 品牌id
     */
    @NotNull
    private Long brandId;
    /**
     * 品牌名称
     */
    @NotNull
    private String brandName;
    /**
     * 审核通过时间
     *
     * <p>供应商账期为 GOODS_AUDIT (按商品审核通过时间每 N 日结算) 时, 该 SPU 的账单周期起点。
     * 仅真正审核通过时写入; 存量为空时结算日回退按 MONTH_ONLY 推算。</p>
     */
    private LocalDateTime auditPassTime;
    /**
     * 售卖状态 0 下架 1 上架
     */
    @NotNull
    private CommonEnum.YesOrNo saleState;
    /**
     * 是否包邮 0 不包邮 1 包邮
     */
    @NotNull
    private Integer freePost;

    /**
     * 冗余: 建议零售价(to c)
     */
    private Money unitPrice;

    /**
     * 让利比例
     */
    private Integer discountRate;

    /**
     * 渠道类型 0 供货商品 1 自营商品 2 外部商品
     */
    private SpuEnum.ChannelType channelType;

    /**
     * 外部供应链商品ID
     */
    private String outSpuId;

    /** 直接供货平台，区别于 SKU 的价格渠道。 */
    private PlatformTypeEnum platformType;

    /**
     * 销售属性: 如: 颜色,尺码
     */
    @NotNull
    private List<ApiSpuAttributeVO> saleAttributeList;
    /**
     * 参数属性: 附加的 kv 描述数据
     */
    private List<ApiSpuAttributeVO> paramAttributeList;
    /**
     * 总销量
     */
    private Integer sellNum;
    /**
     * 状态
     */
    private SpuEnum.State state;
    /**
     * 冗余: 供货价起始
     */
    private Money supplierPriceBegan;

    /**
     * 供货价区间上限
     * @ext 由审核通过时的 SKU 供货价聚合得出
     */
    private Money supplierPriceEnd;

    /**
     * 销售价区间下限
     * @ext 由审核通过时的 SKU 销售价聚合得出
     */
    private Money salePriceBegan;

    /**
     * 销售价区间上限
     * @ext 由审核通过时的 SKU 销售价聚合得出
     */
    private Money salePriceEnd;

    /**
     * 市场价 (市场参考价) 区间下限
     * @ext 由 SKU 市场价聚合得出, 与商品中心 SpuExpandVO 口径一致
     */
    private Money marketPriceBegan;

    /**
     * 市场价 (市场参考价) 区间上限
     * @ext 由 SKU 市场价聚合得出, 与商品中心 SpuExpandVO 口径一致
     */
    private Money marketPriceEnd;
    /**
     * 运费模板id (查询)
     */
    private Long freightTemplateId;
    /**
     * 运费模板名称
     */
    @JsonUnwrapped(prefix = "freightTemplate")
    private FreightTemplateInfo freightTemplate;
    /**
     * 发货时效类型
     */
    private SpuEnum.DeliverTimeType deliverTimeType;
    /**
     * 最大发货天数
     */
    private Integer maxDeliverDay;
    /**
     * 归属人
     */
    private Long accountId;
    /** 自有供应商经营行业名称。 */
    private String industryName;
    private Money salePrice;

    /**
     * 商品信息
     */
    private MarketGoodsInfoVO goodsInfo;


}
