package com.newzkl.platform.base.biz.auth.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 按账号批量查角色入参
 *
 * @author KC
 */
@Data
public class RoleAccountRpcQuery implements Serializable {

    /**
     * 所属端
     */
    private AccountEnum.Client client;

    /**
     * 账号ID列表
     */
    @NotNull(message = "账号ID列表不能为空")
    private List<Long> accountIdList;

    /**
     * 构造按账号批量查角色入参
     *
     * @param client        所属端
     * @param accountIdList 账号ID列表
     * @return 查询入参
     */
    public static RoleAccountRpcQuery of(AccountEnum.Client client, List<Long> accountIdList) {
        RoleAccountRpcQuery query = new RoleAccountRpcQuery();
        query.setClient(client);
        query.setAccountIdList(accountIdList);
        return query;
    }
}
