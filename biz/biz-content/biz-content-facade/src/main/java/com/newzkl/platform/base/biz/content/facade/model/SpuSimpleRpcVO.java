package com.newzkl.platform.base.biz.content.facade.model;

import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SPU 简要信息
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SpuSimpleRpcVO extends BaseInfo {

    /**
     * 商品编码
     */
    private String code;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品主图
     */
    private String img;
}
