package com.newzkl.platform.base.biz.market.model.dto.market;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 权益激活命令
 *
 * <p>兑换码核销不带支付单, orderNo 为空</p>
 */
@Data
public class AccountEntitlementActivateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 端
     */
    private AccountEnum.Client client;

    /**
     * 权益场景
     */
    private PrivilegeEnum.PlanType planType;

    /**
     * 权益名称
     * @ext 取本次套餐名称快照
     */
    private String entitlementName;

    /**
     * 目标等级ID
     */
    private Long levelId;

    /**
     * 目标套餐ID
     */
    private Long packageId;

    /**
     * 本次套餐有效期小时数
     */
    private Integer validityHours;

    /**
     * 支付单号
     * @ext 兑换码核销时为空
     */
    private String orderNo;
}
