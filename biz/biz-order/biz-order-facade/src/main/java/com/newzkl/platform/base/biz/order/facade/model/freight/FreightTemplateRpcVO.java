package com.newzkl.platform.base.biz.order.facade.model.freight;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreePostConditionVO;
import com.newzkl.platform.base.common.ddd.model.vo.RegionVO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 运费模板 RPC 响应
 *
 * @author KC
 */
@Data
public class FreightTemplateRpcVO implements Serializable {

    /**
     * 模板主键
     */
    private Long id;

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
