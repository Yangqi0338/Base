package com.newzkl.platform.base.biz.order.facade.model.common;

import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;

/**
 * @author KC
 *  spu销售属性
 * @date
 */
@Data
public class SkuSaleAttributeApiVO implements Serializable {
    /**
     * 属性名称
     */
    @NotEmpty
    private String name;
    /**
     * 属性值
     */
    @NotEmpty
    private String value;
}
