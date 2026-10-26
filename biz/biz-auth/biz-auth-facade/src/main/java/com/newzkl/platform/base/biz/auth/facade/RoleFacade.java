package com.newzkl.platform.base.biz.auth.facade;

import com.newzkl.platform.base.biz.auth.facade.model.RoleAccountRpcQuery;
import com.newzkl.platform.base.biz.auth.facade.model.RoleBindRpcReq;
import com.newzkl.platform.base.biz.auth.facade.model.SuperAdminBindRpcReq;

import java.util.List;
import java.util.Map;

/**
 * 角色对外契约
 *
 * @author KC
 */
public interface RoleFacade {

    /**
 * 按账号批量查角色ID列表
 *
 * @param query 查询条件 (所属端 + 账号 ID 列表)
 * @return accountId → 角色ID列表
 */
    Map<Long, List<Long>> findRoleByAccount(RoleAccountRpcQuery query);

    /**
 * 按账号批量查角色编码列表
 *
 * @param query 查询条件 (所属端 + 账号 ID 列表)
 * @return accountId → 角色编码列表, 无角色返回空列表
 */
    Map<Long, List<String>> findRoleCodeByAccount(RoleAccountRpcQuery query);

    /**
 * 为账号绑定角色, 全量替换并重算派生权限, 同步清账号权限/角色缓存
 *
 * @param req 绑定入参 (所属端 + 账号ID + 角色ID集合, 空集视为清空)
 */
    void bindRoles(RoleBindRpcReq req);

    /**
 * 追加绑定指定端超级管理员角色到账号并重算派生权限, 同步清缓存
 *
 * @param req 绑定入参 (所属端 + 账号ID)
 */
    void bindSuperAdmin(SuperAdminBindRpcReq req);
}
