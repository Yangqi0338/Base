package com.newzkl.platform.base.biz.goods.model.goods.vo.spu;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;

/**
 * SPU 属性 (销售属性 / 参数属性共用)
 *
 * <p>并入 {@code spu.sale_attribute} / {@code spu.param_attribute} JSON 列后只保留
 * {@code name} + {@code value}: 原 {@code id}/{@code spuId}/{@code type} 脱离旧
 * {@code spu_attribute} 表后无归属意义, {@code BaseRes} 审计字段也不再随属性下发。
 * 存量 JSON 里的多余 key 由读侧忽略。</p>
 *
 * @author fang
 */
@Data
public class SpuAttributeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 属性名称
     */
    @NotEmpty
    private String name;

    /**
     * 属性值
     * @ext 销售/参数属性统一 JSON 数组串, 如 {@code ["黑色","白色"]}
     */
    @NotEmpty
    private String value;
}
