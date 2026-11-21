package com.newzkl.platform.base.biz.market.model.req.market;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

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
     * 供应商账号ID
     */
    @NotNull
    private Long supplierId;

    /**
     * 供应商名称快照，为空时使用供应商主数据名称
     */
    private String supplierName;
}
