package com.newzkl.platform.base.biz.tenant.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 租户供应商视图
 *
 * @author KC
 */
@Data
public class TenantSupplierVO {

    /**
     * 供应商账号 ID
     */
    private Long id;

    /**
     * 供应商名称
     */
    private String name;

    /**
     * 企业名称
     */
    private String companyName;

    /**
     * 供应商状态
     */
    private SupplierEnum.State state;

    /**
     * 入驻审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 平台审核状态
     */
    private AuditEnum.State platformAuditState;

    /**
     * 入驻时间
     */
    private LocalDateTime inTime;

    /**
     * 售出商品件数
     */
    private Long goodsCount;

    /**
     * 成交金额
     */
    private Money tradeAmount;
}
