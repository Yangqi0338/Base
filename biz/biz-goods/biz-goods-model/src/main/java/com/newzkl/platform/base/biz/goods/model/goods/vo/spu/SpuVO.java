package com.newzkl.platform.base.biz.goods.model.goods.vo.spu;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.util.NumberUtils;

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
    private String video;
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
    /**
     * 账号ID (查询) 0 平台 1 怡亚通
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
     * 运费模板名称
     */
    private String freightTemplateName;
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
     * 销量 (字段保存真实销量; 对外出参经 {@link #getSellNum()} 充血为真实+虚拟)
     *
     * <p>对外展示口径: 真实销量 + {@code expand.virtualSaleNum} 虚拟销量 (虚拟缺省按 0)。
     * 字段本身只存真实值, 供内部读写; 序列化走充血 getter。</p>
     */
    private Integer sellNum;

    /**
     * 对外销量 = 真实销量 + 虚拟销量 (Res 充血)
     *
     * <p>真实销量为字段 {@code sellNum} (BI 宽表回填/库列 {@code sell_num}),
     * 虚拟销量取 {@code expand.virtualSaleNum} 快照; 虚拟缺失按 0。
     * 真实销量为 null (未回填) 时返回 null, 不虚构 0。</p>
     *
     * @return 对外展示销量
     */
    public Integer getSellNum() {
        if (sellNum == null) {
            return null;
        }
        Integer virtualSaleNum = expand == null ? null : expand.getVirtualSaleNum();
        return sellNum + (virtualSaleNum == null ? 0 : virtualSaleNum);
    }
    /**
     * 冗余: 毛利率
     */
    private Integer profit;
    /**
     * 冗余:审批状态 (0,"待用户提交";1,"待审核";2,"通过",3,"未通过",4,"终止")
     */
    private AuditEnum.State auditState;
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

    /** 是否选中 */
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
