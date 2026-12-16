package com.newzkl.platform.base.biz.goods.model.goods.vo.spu;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * spu
 *
 * @author fang
 */
@Data
public class SpuVO extends BaseRes implements Serializable {
    /**
     * 当前访问者有权查看的商品标签
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<DisplayTagVO> tags = List.of();

    /**
     * 商品 id (存证业务编号, 商品审核通过存证以 spuId 取号)
     *
     * @return 主键
     */
    @Override
    @ChainBizNoField(bizType = BlockchainEnum.BizType.GOODS_AUDIT, accountType = PurseEnum.User.SUPPLIER)
    public Long getId() {
        return super.getId();
    }

    /**
     * 名称 (查询)
     */
    @NotEmpty
    public String name;
    /**
     * 编码 (查询)
     */
    private String code;
    /**
     * 标题 (查询)
     */
    private String title;
    /**
     * 轮播图
     */
    private String scrollImg;
    /**
     * 搜索关键字, 逗号隔开
     */
    private String searchKey;
    /**
     * 图片
     */
    @NotEmpty
    private String img;
    /**
     * 视频
     */
    @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
    private List<String> video;
    /**
     * 详情
     */
    private String detail;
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
     * 账号ID (查询) 0 平台
     */
    private Long accountId;
    /**
     * 所属平台分类 (查询)
     */
    @NotNull
    private Long categoryId;
    /**
     * 品牌id (查询)
     */
    private Long brandId;
    /**
     * 运费模板id (查询)
     */
    private Long freightTemplateId;
    /**
     * 运费模板信息 (展开输出, 字段前缀 freightTemplate — 如 freightTemplateName / freightTemplateFreePost 等)
     */
    @JsonUnwrapped(prefix = "freightTemplate")
    private FreightTemplateInfo freightTemplate;
    /**
     * 发货时效类型 0 三日内 1 大于三日 (查询)
     */
    private SpuEnum.DeliverTimeType deliverTimeType;
    /**
     * 最大发货天数
     */
    private Integer maxDeliverDay;
    /**
     * 状态 0:仓库中 2:上架中 3:待上架 (查询)
     */
     private SpuEnum.State state;
    /**
     * 外部商品状态：0、已上架 1、已下架
     */
    private Integer outState;
    /**
     * 选品数量
     */
    private Integer selectionNum;
    /**
     * 平台销售额
     */
    private Money adminSaleAmount;
    /**
     * 渠道商销售额
     */
    private Money channelSaleAmount;
    /**
     * 销售金额
     */
    private Money saleAmount;
    /**
     * 售后数量
     */
    private Integer refundNum;
    /**
     * sku列表
     */
    @NotEmpty
    private List<SkuVO> skuList;
    /**
     * 销售属性
     */
    @NotEmpty
    private List<SpuAttributeVO> spuSaleAttributeList;
    /**
     * 参数属性
     */
    private List<SpuAttributeVO> spuParamAttributeList;
    /**
     * 角色ID
     */
    private AccountEnum.Identity identity;
    /**
     * 供应商销售金额
     */
    private Money supplierSaleAmount;
    /**
     * 最大利润
     */
    private Money maxProfit;
    /**
     * 冗余: 市场价
     */
    private Money marketPrice;
    /**
     * 冗余: 供货价
     */
    private Money supplyPrice;
    /**
     * 冗余: 供货价起始
     */
    private Money supplyPriceBegan;
    /**
     * 冗余: 供货价结束
     */
    private Money supplyPriceEnd;
    /**
     * 冗余: 销售价
     */
    private Money salePrice;
    /**
     * 冗余: 建议零售价
     */
    private Money unitPrice;
    /**
     * 销量 (只保存并返回真实销量)
     *
     * <p>虚拟销量仍保留在 {@code expand.virtualSaleNum} 的存储/生成流程中,
     * 但不再参与查询出参；真实销量为 null (未回填) 时保持 null。</p>
     */
    private Integer sellNum;

    /**
     * 取真实销量
     *
     * @return 真实销量, 未回填时为 null
     */
    public Integer getSellNum() {
        return sellNum;
    }
    /**
     * 冗余: 毛利率
     */
    private Integer profit;
    /**
     * 冗余:审批状态 (0,"待用户提交";1,"待审核";2,"通过",3,"未通过",4,"终止")
     */
    private AuditEnum.State auditState;

    /** 平台复审是否通过，1 已通过，0 未通过。 */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private CommonEnum.YesOrNo platformAuditFlag;

    /**
     * 冗余:审核通过时间 (GOODS_AUDIT 账期下该 SPU 的账单周期起点; 仅真正审核通过时写入)
     */
    private LocalDateTime auditPassTime;
    /**
     * 冗余:最后拒绝原因: 状态变更未待用户提交前的最后一次拒绝原因
     */
    private String lastRefuseReason;
    /**
     * 冗余: 是否是包邮模板
     */
    private Integer freePost;
    /**
     * 冗余: 是否限购
     */
    private Integer limitBuy;
    /**
     * 冗余: 是否上传了视频
     */
    private Integer uploadVideoFlag;

    /**
     * 让利比例
     */
    private Integer discountRate;
    /**
     * 规格类型
     * @see SpuEnum.SpecType
     */
    private String specType;
    /**
     * 最小计价数
     */
    private Double minPricingNum;

    /**
     * 是否选中
     */
    private Boolean choose = false;
    /**
     * 市场数量
     */
    private Integer marketNum;

    /**
     * 行业名称
     */
    private String industryName;

    /**
     * 扩展字段 (由 {@code @JsonUnwrapped} 平展输出, 对外契约不变)
     */
    @JsonUnwrapped
    private SpuExpandVO expand;

    /**
     * 取扩展字段
     *
     * <p>惰性初始化, 免调用方逐处判空</p>
     *
     * @return 扩展字段, 恒不为 null
     */
    public SpuExpandVO getExpand() {
        if (expand == null) {
            expand = new SpuExpandVO();
        }
        return expand;
    }

    /**
     * 取总库存
     *
     * <p>无独立字段, 按 skuList 各 SKU 库存求和; SKU 库存为空按 0 计, 无 SKU 返回 0</p>
     *
     * @return 总库存
     */
    public Integer getStock() {
        if (skuList == null || skuList.isEmpty()) {
            return 0;
        }
        int stock = 0;
        for (SkuVO sku : skuList) {
            if (sku.getStock() != null) {
                stock += sku.getStock();
            }
        }
        return stock;
    }

    /**
     * 关联短视频素材主键列表
     */
    private List<Long> videoIds;

    /**
     * 商品视频
     */
    private List<VideoVO> videoList;

    @Data
    public static class VideoVO implements Serializable {
        /**
         * 短视频素材主键
         */
        private Long id;

        /**
         * 视频路径
         */
        private String path;
        /**
         * 商品id
         */
        private Long spuId;

        /**
         * 封面路径
         */
        private String coverPath;

        /**
         * 视频时长(毫秒)
         */
        private Integer durationMs;
    }
}
