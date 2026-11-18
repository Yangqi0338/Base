package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 持久化标签结果
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SpuTagCodeVO implements Serializable {
    /**
     * 平台原始商品主键
     */
    private Long spuId;
    /**
     * 稳定标签编码
     */
    private String code;
}
