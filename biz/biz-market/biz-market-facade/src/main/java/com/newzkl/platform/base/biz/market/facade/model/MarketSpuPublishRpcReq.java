package com.newzkl.platform.base.biz.market.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * SPU 发布到租户专属市场请求
 *
 * @author KC
 */
@Data
public class MarketSpuPublishRpcReq implements Serializable {

    /**
     * 租户 ID
     */
    @NotNull
    private Long tenantId;

    /**
     * SPU ID
     */
    @NotNull
    private Long spuId;
}
