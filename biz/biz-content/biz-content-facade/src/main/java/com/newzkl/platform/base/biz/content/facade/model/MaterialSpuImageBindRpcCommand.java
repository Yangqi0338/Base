package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 商品图片素材准备入参
 */
@Data
public class MaterialSpuImageBindRpcCommand implements Serializable {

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
     * 图片地址
     */
    private String url;
}
