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
     * 渠道账号 ID
     */
    private Long channelId;

    /**
     * 供应商账号 ID，汇总场景为空
     */
    private Long supplierId;

    /**
     * 售出商品件数
     */
    private Long goodsCount;

    /**
     * 成交金额
     */
    private Money tradeAmount;
}
