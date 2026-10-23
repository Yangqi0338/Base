package com.newzkl.platform.base.biz.goods.model.dto;

import lombok.Data;

import java.util.Map;
import java.util.Set;

/**
 * SPU 属性差异结果
 */
@Data
public class SpuAttributeDiffRes {
    /**
     * 更新类型
     * 1-未修改, 2-值已修改, 3-结构已修改(需覆盖)
     */
    private Integer updateType;

    /**
     * 新增的属性值
     * key=属性名, value=新增的值集合
     */
    private Map<String, Set<String>> addSpuSaleAttributeValue;

    /**
     * 删除的属性值
     * key=属性名, value=删除的值集合
     */
    private Map<String, Set<String>> deleteSpuSaleAttributeValue;
}
