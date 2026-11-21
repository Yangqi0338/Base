package com.newzkl.platform.base.biz.account.model.entitlement.req;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 权益激活入参
 *
 * <p>由购买或兑换调用方读取套餐配置后传入套餐名称与有效期, 权益域不读取套餐表</p>
 *
 * @author KC
 */
@Data
public class EntitlementActivateReq implements Serializable {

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
