package com.newzkl.platform.base.biz.market.model.req.market;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 市场供应商绑定请求
 */
@Data
public class MarketSupplierBindReq {

    /**
     * 市场ID
     */
    @NotNull
    private Long marketId;

    /**
     * 目标供应商账号集合，空列表表示解除全部供应商绑定
     */
    @NotNull
    private List<@NotNull Long> supplierIds;
}
