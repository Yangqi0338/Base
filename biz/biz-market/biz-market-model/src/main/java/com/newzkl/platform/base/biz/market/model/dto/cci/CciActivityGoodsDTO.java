package com.newzkl.platform.base.biz.market.model.dto.cci;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * CCI 分销活动商品领域对象
 *
 * <p>goodsName 起至 spuState 为查询时实时富化的展示字段 (铺货侧/商品中心), 不落库不持久化</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityGoodsDTO extends BaseDTO {

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 渠道商ID
     * @ext 选品来源 = 渠道商已选品列表
     */
    private Long channelId;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * 商品名称
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private String goodsName;

    /**
     * 商品主图
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private String mainImg;

    /**
     * 商品编号
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private String spuCode;

    /**
     * 商品类目名称
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private String categoryName;

    /**
     * 商品展示标签
     * @ext 查询时商品中心实时富化 (如 独家/知产/已存证), 不落库
     */
    private List<DisplayTagVO> tags;

    /**
     * 商品销售价 (单值)
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private Money sellPrice;

    /**
     * 销售价区间下限
     * @ext 查询时商品中心实时富化 (SKU 销售价聚合), 不落库
     */
    private Money sellPriceBegan;

    /**
     * 销售价区间上限
     * @ext 查询时商品中心实时富化 (SKU 销售价聚合), 不落库
     */
    private Money sellPriceEnd;

    /**
     * 供货价区间下限
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money supplierPriceBegan;

    /**
     * 供货价区间上限
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money supplierPriceEnd;

    /**
     * 建议零售价
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money unitPrice;

    /**
     * 市场参考价区间下限
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money marketPriceBegan;

    /**
     * 市场参考价区间上限
     * @ext 查询时商品中心实时富化, 不落库
     */
    private Money marketPriceEnd;

    /**
     * 总库存
     * @ext 查询时商品中心 SKU 库存求和实时富化, 不落库
     */
    private Integer stockNum;

    /**
     * 商品销量
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private Integer sellNum;

    /**
     * SPU 上下架状态
     * @ext 查询时铺货侧实时富化, 不落库
     */
    private SpuEnum.State spuState;

    /**
     * 商品 CCI 奖励值
     * @ext C 端展示"返 XX CCI"按 commissionUnit 折算, 与活动奖励配置的 cciAmount 独立
     */
    private Money commissionCci;

    /**
     * 商品 CCI 奖励单位
     * @ext FIXED=固定值 (展示原值个数), PERCENT=百分比 (按商品价折算展示个数); 存量数据缺省按 FIXED
     */
    private CciActivityEnum.AwardUnit commissionUnit;

    /**
     * 商品状态
     * @ext 有效行才可展示/下单, 复用 CommonEnum.YesOrNo
     */
    private CommonEnum.YesOrNo state;

    /**
     * 失效标记
     * @ext NORMAL=1 正常, INVALID=0 失效; 商品在架联动 (下架置失效, 重新上架恢复), 与 state 人工移除解耦
     */
    private CciActivityEnum.GoodsFlag validFlag;
}
