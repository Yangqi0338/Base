package com.newzkl.platform.base.biz.market.model.dto.cci;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * CCI 分销活动商品领域对象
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
     * 商品快照
     * @ext JSON 列, 选品落库时固化名称/主图/销售价
     */
    private CciGoodsSnapshot goodsSnapshot;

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
