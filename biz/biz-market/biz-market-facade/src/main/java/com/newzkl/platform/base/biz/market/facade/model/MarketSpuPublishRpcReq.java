package com.newzkl.platform.base.biz.market.facade.model;

import com.newzkl.platform.base.common.ddd.facade.RpcReq;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * SPU 发布到租户专属市场请求
 *
 * @author KC
 */
@Data
public class MarketSpuPublishRpcReq extends RpcReq {

    /**
     * 租户渠道账号 ID
     */
    @NotNull
    private Long channelId;

    /**
     * SPU ID
     */
    @NotNull
    private Long spuId;
}
