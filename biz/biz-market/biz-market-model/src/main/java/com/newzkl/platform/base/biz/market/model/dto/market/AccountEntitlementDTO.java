package com.newzkl.platform.base.biz.market.model.dto.market;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 账号权益视图
 */
@Data
public class AccountEntitlementDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 权益ID
     */
    private Long id;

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
     * @ext 激活时套餐名称快照
     */
    private String entitlementName;

    /**
     * 等级ID
     */
    private Long levelId;

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 到期时间
     */
    private LocalDateTime endTime;

    /**
     * 权益状态
     */
    private EntitlementEnum.State state;

    /**
     * 最近一次支付单号
     * @ext 兑换码核销时为空
     */
    private String orderNo;
}
