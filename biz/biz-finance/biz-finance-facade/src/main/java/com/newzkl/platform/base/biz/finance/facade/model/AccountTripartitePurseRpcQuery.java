package com.newzkl.platform.base.biz.finance.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 账户三方钱包查询入参
 *
 * <p>跨域调用方按账户查询其三方支付钱包信息</p>
 *
 * @author KC
 */
@Data
public class AccountTripartitePurseRpcQuery implements Serializable {

    /**
     * 账户ID
     *
     * @ext 必填, 为空时仓储层会跳过该条件返回任意账户的三方钱包, 资金安全故强制校验
     */
    @NotNull(message = "账户ID不能为空")
    private Long accountId;

    /**
     * 按账户构造查询入参
     *
     * @param accountId 账户ID
     * @return 账户三方钱包查询入参
     */
    public static AccountTripartitePurseRpcQuery of(Long accountId) {
        AccountTripartitePurseRpcQuery query = new AccountTripartitePurseRpcQuery();
        query.setAccountId(accountId);
        return query;
    }
}
