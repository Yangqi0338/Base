package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 商品营销短视频准备入参
 */
@Data
public class MaterialSpuVideoBindRpcCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 当前账号 ID
     */
    @NotNull
    private Long accountId;

    /**
     * 选中的素材 ID
     */
    private Long materialId;

    /**
     * 视频地址
     */
    private String url;
}
