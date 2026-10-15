package com.newzkl.platform.base.biz.auth.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 账号绑定角色入参
 *
 * @author KC
 */
@Data
public class RoleBindRpcReq implements Serializable {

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
     * 角色ID列表
     *
     * @ext 全量替换, 空集视为清空
     */
    private List<Long> roleIdList;

    /**
     * 构造账号绑定角色入参
     *
     * @param client     所属端
     * @param accountId  账号ID
     * @param roleIdList 角色ID列表
     * @return 绑定入参
     */
    public static RoleBindRpcReq of(AccountEnum.Client client, Long accountId, List<Long> roleIdList) {
        RoleBindRpcReq req = new RoleBindRpcReq();
        req.setClient(client);
        req.setAccountId(accountId);
        req.setRoleIdList(roleIdList);
        return req;
    }
}
