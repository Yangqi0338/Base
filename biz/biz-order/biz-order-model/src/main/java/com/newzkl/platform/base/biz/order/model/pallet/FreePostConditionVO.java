package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import lombok.Data;

/**
 * 包邮条件
 *
 * @author KC
 */
@Data
public class FreePostConditionVO {
    /**
     * 包邮条件类型 1:满件包邮 2:满金额包邮
     */
    private ExpressEnum.FreePostType type;
    /**
     * 条件值
     */
    private Integer value;
}