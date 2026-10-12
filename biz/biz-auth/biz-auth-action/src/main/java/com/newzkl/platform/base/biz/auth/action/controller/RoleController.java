package com.newzkl.platform.base.biz.auth.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.auth.action.cmd.AssignPermissionCommand;
import com.newzkl.platform.base.biz.auth.action.cmd.BindAccountCommand;
import com.newzkl.platform.base.biz.auth.action.cmd.BindRoleCommand;
import com.newzkl.platform.base.biz.auth.domain.service.RoleDomain;

import com.newzkl.platform.base.biz.auth.model.permission.req.RoleQuery;
import com.newzkl.platform.base.biz.auth.model.permission.req.RoleReq;
import com.newzkl.platform.base.biz.auth.model.permission.vo.RoleRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理
 *
 * @author KC
 */
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
@FuncPermission("角色管理")
public class RoleController {

    private final RoleDomain roleDomain;

    /**
     * 分页查询角色
     *
     * @param query 查询条件
     * @return 角色分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<RoleRes>> page(@RequestBody RoleQuery query) {
        return PlatformResult.success(roleDomain.page(query));
    }

    /**
     * 列出全部角色
     *
     * @return 角色列表
     */
    @GetMapping("/list")
    public PlatformResult<List<RoleRes>> list() {
        return PlatformResult.success(roleDomain.listAll());
    }

    /**
     * 角色详情
     *
     * @param id 角色ID
     * @return 角色详情
     */
    @GetMapping("/detail/{id}")
    @ApiPending
    public PlatformResult<RoleRes> detail(@PathVariable Long id) {
        return PlatformResult.success(roleDomain.detail(id));
    }

    /**
     * 保存角色(新增/修改)
     *
     * <p>合并旧 {@code POST /create} 与 {@code PUT /update}: 入参同为 {@link RoleReq}(含 id),
     * 按 id 有无分流 —— 空则 {@code create} 返回新 id, 非空则 {@code update} 返回入参 id。
     * 原「创建角色」「更新角色」两功能权限点合并为「保存角色」, 权限粒度变粗。</p>
     *
     * @param req 角色入参(id 为空新增, 非空修改)
     * @return 主键ID
     */
    @PostMapping("/save")
    @FuncPermission("保存角色")
    public PlatformResult<Long> save(@RequestBody @Validated RoleReq req) {
        Long id = req.getId();
        if (id == null) {
            return PlatformResult.success(roleDomain.create(req));
        }
        roleDomain.update(req);
        return PlatformResult.success(id);
    }

    /**
     * 删除角色
     *
     * @param id 角色ID
     * @return 空结果
     */
    @PostMapping("/delete/{id}")
    @FuncPermission("删除角色")
    @ApiPending
    public PlatformResult<Object> delete(@PathVariable Long id) {
        roleDomain.delete(id);
        return PlatformResult.success();
    }

    /**
     * 为角色分配权限
     *
     * @param id  角色ID
     * @param cmd 权限ID集合
     * @return 空结果
     */
    @PostMapping("/assignPermissions/{id}")
    @FuncPermission("分配权限")
    @ApiPending
    public PlatformResult<Object> assignPermissions(@PathVariable Long id, @RequestBody AssignPermissionCommand cmd) {
        roleDomain.assignPermissions(id, cmd.permissionIds());
        return PlatformResult.success();
    }

    /**
     * 绑定账号到角色
     *
     * @param id  角色ID
     * @param cmd 账号ID集合
     * @return 空结果
     */
    @PostMapping("/bindAccounts/{id}")
    @FuncPermission("绑定账号")
    @ApiPending
    public PlatformResult<Object> bindAccounts(@PathVariable Long id, @RequestBody BindAccountCommand cmd) {
        roleDomain.bindAccounts(SecurityUtils.getClient(), id, cmd.accountIds());
        return PlatformResult.success();
    }

    /**
     * 绑定角色到账号
     *
     * <p>全量替换指定账号的角色集合并重算派生权限。端由当前登录 client 推导, 角色须同端。
     * 迁移自 adopt-chicken {@code EmpController#bindRoles}, 语义对齐并适配中台多端隔离。</p>
     *
     * @param id  账号ID
     * @param cmd 角色ID集合
     * @return 空结果
     */
    @PostMapping("/{id}/bindRoles")
    @FuncPermission("绑定角色")
    @ApiPending
    public PlatformResult<Void> bindRoles(@PathVariable Long id, @RequestBody BindRoleCommand cmd) {
        roleDomain.bindRoles(SecurityUtils.getClient(), id, cmd.roleIds());
        return PlatformResult.success();
    }
}
