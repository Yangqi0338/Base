package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 按账号ID查账号入参
 *
 * @author KC
 */
@Data
public class AccountIdRpcQuery implements Serializable {

    /**
     * 所属端
     */
    private AccountEnum.Client client;

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 构造按账号ID查账号入参
     *
     * @param client    所属端
     * @param accountId 账号ID
     * @return 查询入参
     */
    public static AccountIdRpcQuery of(AccountEnum.Client client, Long accountId) {
        AccountIdRpcQuery query = new AccountIdRpcQuery();
        query.setClient(client);
        query.setAccountId(accountId);
        return query;
    }
}
