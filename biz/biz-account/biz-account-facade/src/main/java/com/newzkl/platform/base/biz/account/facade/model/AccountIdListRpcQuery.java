package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 按账号ID批量查账号入参
 *
 * @author KC
 */
@Data
public class AccountIdListRpcQuery implements Serializable {

    /**
     * 所属端
     */
    private AccountEnum.Client client;

    /**
     * 账号ID列表
     */
    private List<Long> accountIdList;

    /**
     * 构造批量查账号入参
     *
     * @param client        所属端
     * @param accountIdList 账号ID列表
     * @return 查询入参
     */
    public static AccountIdListRpcQuery of(AccountEnum.Client client, List<Long> accountIdList) {
        AccountIdListRpcQuery query = new AccountIdListRpcQuery();
        query.setClient(client);
        query.setAccountIdList(accountIdList);
        return query;
    }
}
