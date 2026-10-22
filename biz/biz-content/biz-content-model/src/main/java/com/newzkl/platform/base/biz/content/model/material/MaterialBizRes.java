package com.newzkl.platform.base.biz.content.model.material;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 素材业务列表结果
 *
 * <p>在素材字段基础上平展关联商品信息, 供旧短视频列表直接消费</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialBizRes extends MaterialRes {

    /**
     * 关联商品 (平展输出 code/name/img/id)
     * @ext 无关联时为空对象
     */
    @JsonUnwrapped(prefix = "spu")
    private SpuSimpleVO spu;
}
