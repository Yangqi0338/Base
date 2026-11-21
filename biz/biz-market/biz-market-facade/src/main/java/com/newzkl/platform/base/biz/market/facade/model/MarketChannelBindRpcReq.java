package com.newzkl.platform.base.biz.market.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商继承供应商市场入参
 */
@Data
public class MarketChannelBindRpcReq implements Serializable {

    /**
     * 渠道商账号ID
     */
    @NotNull
    private Long channelId;

    /**
     * 供应商账号ID
     */
    @NotNull
    private Long supplierId;
}
