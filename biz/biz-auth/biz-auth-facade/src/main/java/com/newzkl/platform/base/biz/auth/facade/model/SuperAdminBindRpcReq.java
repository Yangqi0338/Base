package com.newzkl.platform.base.biz.auth.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 账号绑定超级管理员入参
 *
 * @author KC
 */
@Data
public class SuperAdminBindRpcReq implements Serializable {

    /**
     * 所属端
     */
    private AccountEnum.Client client;

    /**
     * 账号ID
     */
    @NotNull(message = "账号ID不能为空")
    private Long accountId;

    /**
     * 构造账号绑定超级管理员入参
     *
     * @param client    所属端
     * @param accountId 账号ID
     * @return 绑定入参
     */
    public static SuperAdminBindRpcReq of(AccountEnum.Client client, Long accountId) {
        SuperAdminBindRpcReq req = new SuperAdminBindRpcReq();
        req.setClient(client);
        req.setAccountId(accountId);
        return req;
    }
}
