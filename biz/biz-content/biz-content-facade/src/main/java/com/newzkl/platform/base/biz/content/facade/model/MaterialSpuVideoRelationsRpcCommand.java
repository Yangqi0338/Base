package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 商品营销短视频批量关联入参
 */
@Data
public class MaterialSpuVideoRelationsRpcCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 当前账号 ID
     */
    @NotNull
    private Long accountId;

    /**
     * 商品 ID
     */
    @NotNull
    private Long spuId;

    /**
     * 已准备的商品短视频素材 ID，按展示顺序
     */
    @NotEmpty
    private List<@NotNull Long> materialIds;
}
