package com.newzkl.platform.base.biz.content.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * SPU 视频绑定数量视图
 */
@Data
public class MaterialSpuVideoCountRpcVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * SPU 主键
     */
    private Long spuId;

    /**
     * 绑定的不同视频素材数量
     */
    private Integer videoCount;
}
