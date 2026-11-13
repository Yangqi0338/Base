package com.newzkl.platform.base.biz.goods.model.goods.vo.spu;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreePostConditionVO;
import com.newzkl.platform.base.common.ddd.model.vo.RegionVO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 运费模板信息 (SPU 详情附带, 由 SpuVO 经 @JsonUnwrapped prefix=freightTemplate 展开输出)
 *
 * <p>字段与 {@code FreightTemplateDTO} 一致, 去掉 {@code accountId} 和 BaseDTO 基础字段;
 * 嵌套类型 {@link FreePostConditionVO}/{@link RegionVO} 统一引用 ddd-model 公共 VO。</p>
 *
 * @author KC
 */
@Data
public class FreightTemplateInfo implements Serializable {

    /**
     * 名称
     */
    private String name;

    /**
     * 是否包邮
     */
    private CommonEnum.YesOrNo freePost;

    /**
     * 是否合并计算
     */
    private CommonEnum.YesOrNo isGroupCalculate;

    /**
     * 计价方式
     */
    private ExpressEnum.PriceType pricingManner;

    /**
     * 是否指定条件包邮
     */
    private CommonEnum.YesOrNo isFreePostCondition;

    /**
     * 是否默认模板
     */
    private CommonEnum.YesOrNo isDefault;

    /**
     * 包邮条件
     */
    private FreePostConditionVO freePostCondition;

    /**
     * 地区运费规则
     */
    private List<RegionVO> regionSpec;
}
