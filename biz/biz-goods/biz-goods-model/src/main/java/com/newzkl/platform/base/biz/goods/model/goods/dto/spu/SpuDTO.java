package com.newzkl.platform.base.biz.goods.model.goods.dto.spu;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * spu 操作对象
 * @author muc_fang
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SpuDTO extends BaseDTO {
    /**
     * 编码 (查询)
     */
    private String code;
    /**
     * 渠道类型 0 供货商品 1 自营商品
     * @see SpuEnum.ChannelType
     */
    private SpuEnum.ChannelType channelType;
    /**
     * 角色ID
     */
    private AccountEnum.Identity identity;
    /**
     * 真实销量 (查询回显, 列 spu.sell_num)
     *
     * <p>由 DO 透传供详情/列表出参使用, 不接受前端入参覆盖
     * (写入口在 controller 显式置空)</p>
     */
    private Integer sellNum;
    /**
     * 商品名称
     */
    @NotNull(message = "name?")
    private String name;
    /**
     * 标题 (查询)
     */
    private String title;
    /**
     * 轮播图
     */
    private String scrollImg;
    /**
     * ** 搜索关键字,逗号隔开
     */
    private String searchKey;
    /**
     * 图片
     */
    @NotEmpty(message = "img?")
    private String img;
    /**
     * 视频
     */
    private List<String> video;
    /**
     * 详情
     */
    private String detail;
    /**
     * 自定义类型. 0 供应商商品 (查询)
     */
    private Integer customType;
    /**
     * 账号ID (查询)
     */
    private Long accountId;
    /**
     * 所属平台分类 (查询)
     */
    @NotNull(message = "categoryId?")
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
     * 发货时效类型
     */
    private SpuEnum.DeliverTimeType deliverTimeType;
    /**
     * 最大发货天数
     */
    private Integer maxDeliverDay;
    /**
     * 状态
     */
    private SpuEnum.State state;
    /**
     * sku列表
     */
    @NotEmpty(message = "skuList?")
    private List<SkuDTO> skuList;
    /**
     * 销售属性
     */
    @NotEmpty(message = "spuSaleAttributeList?")
    private List<SpuAttributeVO> spuSaleAttributeList;
    /**
     * 参数属性
     */
    private List<SpuAttributeVO> spuParamAttributeList;
    /**
     * 外部供应链商品ID
     */
    private String outSpuId;

    /** 直接供货平台，区别于 SKU 的价格渠道。 */
    private PlatformTypeEnum platformType;
    /**
     * 外部商品状态：0、已上架 1、已下架
     */
    private PalletGoodsEnum.OutState outState;
    /**
     * 销售区域
     */
    private String limitArea;
    /**
     * 内部属性
     */
    private AuditEnum.State auditState;

    /**
     * 平台审核标记
     */
    private CommonEnum.YesOrNo platformAuditFlag;
    /**
     * 审核通过时间
     *
     * <p>GOODS_AUDIT 账期下该 SPU 的账单周期起点; 仅真正审核通过时写入。</p>
     */
    private LocalDateTime auditPassTime;
    /**
     * 首次上架时间
     *
     * <p>仅首次进入在售状态时写入, 下架重上、修改商品或重新审核不重置。</p>
     */
    private LocalDateTime firstListTime;
    /**
     * 内部属性: 最后拒绝原因: 状态变更未待用户提交前的最后一次拒绝原因
     */
    private String lastRefuseReason;
    /**
     * 冗余: 市场价
     */
    private Money marketPrice;
    /**
     * 冗余: 供货价
     */
    private Money supplyPrice;
    /**
     * 冗余: 销售价(to channel)
     */
    private Money salePrice;
    /**
     * 冗余: 建议零售价(to c)
     */
    private Money unitPrice;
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
     * 刷新spu
     */
    private Boolean refresh;
    /**
     * 最大利润
     */
    private Money maxProfit;
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 扩展字段 (对象直传)
     */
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
}
