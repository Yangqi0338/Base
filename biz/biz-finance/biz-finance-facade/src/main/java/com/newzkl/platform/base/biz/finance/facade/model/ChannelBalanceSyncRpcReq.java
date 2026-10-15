package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商下游充值同步入参
 *
 * <p>开放接口把渠道商下游充值金额同步到其采购金账户</p>
 *
 * @author KC
 */
@Data
public class ChannelBalanceSyncRpcReq implements Serializable {

    /**
     * 渠道商账号ID
     */
    @NotNull(message = "错误的身份信息")
    private Long accountId;

    /**
     * 同步金额
     * @ext 为空或为零时视为无需同步
     */
    private Money amount;

    /**
     * 按渠道商与金额构造同步入参
     *
     * @param accountId 渠道商账号ID
     * @param amount    同步金额
     * @return 渠道商下游充值同步入参
     */
    public static ChannelBalanceSyncRpcReq of(Long accountId, Money amount) {
        ChannelBalanceSyncRpcReq req = new ChannelBalanceSyncRpcReq();
        req.setAccountId(accountId);
        req.setAmount(amount);
        return req;
    }
}
