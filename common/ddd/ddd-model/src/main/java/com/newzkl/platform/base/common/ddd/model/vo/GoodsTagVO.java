package com.newzkl.platform.base.common.ddd.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 商品标签
 *
 * <p>商品信息出参统一使用该结构, 前端按顺序取首个展示, 其余收进 +N 气泡</p>
 *
 * @author KC
 */
@Data
public class GoodsTagVO implements Serializable {

    /**
     * 标签编码
     */
    private Integer code;

    /**
     * 标签文案
     */
    private String name;

    /**
     * 标签分组 1 供货服务 2 内容能力
     */
    private Integer type;
}
