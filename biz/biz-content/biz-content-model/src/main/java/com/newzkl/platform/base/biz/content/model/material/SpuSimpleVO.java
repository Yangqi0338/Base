package com.newzkl.platform.base.biz.content.model.material;

import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import lombok.Data;

import java.io.Serializable;

/**
 * SPU 简要视图
 *
 * @author KC
 */
@Data
public class SpuSimpleVO extends BaseInfo {

    /** 商品编码 */
    private String code;

    /** 商品名称 */
    private String name;

    /** 商品主图 */
    private String img;
}
