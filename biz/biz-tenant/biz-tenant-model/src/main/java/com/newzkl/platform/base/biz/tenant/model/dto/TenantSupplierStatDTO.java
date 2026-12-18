package com.newzkl.platform.base.biz.tenant.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 租户供应商统计
 *
 * @author KC
 */
@Data
public class TenantSupplierStatDTO {

    /**
     * 租户 ID
     */
    private Long tenantId;

    /**
     * 供应商数量
     */
    private Long supplierCount;

    /**
     * 商品数量
     */
    private Long goodsCount;

    /**
     * 交易额
     */
    private Money tradeAmount;
}
