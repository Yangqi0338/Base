package com.newzkl.platform.base.biz.order.model.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * SKU 数量传输对象
 *
 * <p>发货明细 sku+数量</p>
 *
 * @author muc_fang
 */
@Data
public class SkuCountDTO implements Serializable {

    /**
     * sku_id
     */
    private Long skuId;

    /**
     * 数量
     */
    private Integer count;
}
