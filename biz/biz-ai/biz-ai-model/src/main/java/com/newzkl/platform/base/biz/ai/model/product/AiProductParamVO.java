package com.newzkl.platform.base.biz.ai.model.product;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品属性参数建议
 *
 * <p>对应商品表单的属性参数（非销售规格），仅用于前端回填，不落库</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiProductParamVO {

    /**
     * 参数名称
     * @ext 自由文本, 如 产地、材质、风格
     */
    private String name;

    /**
     * 参数值
     * @ext 纯文本, 不需要包装成 JSON 数组串
     */
    private String value;
}
