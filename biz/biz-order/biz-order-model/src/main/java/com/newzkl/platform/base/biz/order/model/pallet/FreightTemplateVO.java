package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.vo.FreePostConditionVO;
import com.newzkl.platform.base.common.ddd.model.vo.RegionVO;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 运费模板 VO
 *
 * @author KC
 */
@Data
public class FreightTemplateVO extends BaseRes {
    /**
     * 账号ID
     */
    private Long accountId;
    /**
     * 名称
     */
    private String name;
    /**
     * 是否包邮
     */
    private CommonEnum.YesOrNo freePost;
    /**
     * 计价方式
     */
    private ExpressEnum.PriceType pricingManner;
    /**
     * 是否指定条件包邮;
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