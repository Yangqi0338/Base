package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import com.newzkl.platform.base.common.ddd.model.vo.FreePostConditionVO;
import com.newzkl.platform.base.common.ddd.model.vo.RegionVO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 运费模板请求
 *
 * @author KC
 */
@Data
public class FreightTemplateReq extends BaseReq {
    /**
     * 账号ID
     */
    private Long accountId;
    /**
     * 名称
     */
    @NotBlank(message = "模板名称不能为空")
    private String name;
    /**
     * 是否包邮
     */
    private CommonEnum.YesOrNo freePost;
    /**
     * 计价方式
     */
    @NotNull(message = "计费方式不能为空")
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
    @NotEmpty(message = "地区运费规则不能为空")
    private List<RegionVO> regionSpec;
}