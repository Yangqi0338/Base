package com.newzkl.platform.base.biz.order.model.pallet;

import cn.hutool.core.util.ObjectUtil;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreePostConditionVO;
import com.newzkl.platform.base.common.ddd.model.vo.RegionVO;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 运费模板
 *
 * @author KC
 */
@Data
public class FreightTemplateDTO extends BaseDTO {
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
     * 是否合并计算
     */
    private CommonEnum.YesOrNo isGroupCalculate;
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

    public void init() {
        if (this.freePost == null) {
            this.freePost = CommonEnum.YesOrNo.NO;
        }
        if (this.freePostCondition == null) {
            this.freePostCondition = new FreePostConditionVO();
        }
        if (ObjectUtil.isEmpty(this.regionSpec)) {
            this.regionSpec = new ArrayList<>();
        }
    }
}