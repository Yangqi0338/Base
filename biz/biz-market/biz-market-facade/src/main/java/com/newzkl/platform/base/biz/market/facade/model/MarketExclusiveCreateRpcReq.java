package com.newzkl.platform.base.biz.market.facade.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 租户专属市场创建请求
 *
 * @author KC
 */
@Data
public class MarketExclusiveCreateRpcReq implements Serializable {

    /**
     * 租户 ID
     */
    @NotNull
    private Long tenantId;

    /**
     * 市场名称
     */
    @NotBlank
    private String marketName;

    /**
     * 市场描述
     */
    private String marketDesc;

    /**
     * 渠道平台账号 ID
     */
    @NotNull
    private Long channelId;
}
