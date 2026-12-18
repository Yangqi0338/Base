package com.newzkl.platform.base.biz.account.domain.policy;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.adapt.api.PermissionApi;
import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.req.AccountReq;
import com.newzkl.platform.base.biz.account.model.req.IdentityRegisterRes;
import com.newzkl.platform.base.biz.account.model.req.SupplierQuery;
import com.newzkl.platform.base.biz.account.model.res.SupplierAuditRes;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Collections;
import java.util.List;

/**
 * 账号身份策略的基础实现
 *
 * @author muc_fang
 */
public abstract non-sealed class AbsIdentityPolicy implements IdentityService {

    @Autowired
    private PermissionApi permissionApi;

    /**
     * 获取当前策略负责的账号身份
     *
     * @return 账号身份
     */
    public abstract AccountEnum.Identity support();

    /**
     * 绑定账号-角色
     *
     * <p>多身份通用能力: 建号后全量替换该账号在本身份所属端下的角色集合。端由 {@link #support()} 推导,
     * 角色须同端。空集视为不绑定, 不清空既有角色。</p>
     *
     * @param accountId  账号 id
     * @param roleIdList 角色 id 集合
     */
    protected void bindRoles(Long accountId, List<Long> roleIdList) {
        if (CollUtil.isEmpty(roleIdList)) {
            return;
        }
        permissionApi.bindRoles(support().getClient(), accountId, roleIdList);
    }

    /**
     * 解绑账号-角色
     *
     * <p>注销时清空该账号在本身份所属端下的全部角色, 底层以空集全量替换实现。端由 {@link #support()} 推导</p>
     *
     * @param accountId 账号 id
     */
    protected void unbindRoles(Long accountId) {
        permissionApi.bindRoles(support().getClient(), accountId, Collections.emptyList());
    }

    /**
     * 默认身份自动授超管
     *
     * <p>注册身份等于所属端 defaultIdentityCode 时, 追加绑定该端 SUPER_ADMIN 角色,
     * 使自助注册的端主账号开箱即拥有全部权限。非默认身份(如后续引入的员工)不触发,
     * 改由管理员分配角色。端无 SUPER_ADMIN 角色则静默跳过</p>
     *
     * @param id 身份记录 ID
     */
    @Override
    public void autoBindDefaultSuperAdmin(Long id) {
        AccountEnum.Identity identity = support();
        AccountEnum.Client client = identity.getClient();
        if (identity.getCode().equals(client.getDefaultIdentityCode())) {
            permissionApi.bindSuperAdmin(client, id);
        }
    }

    @Override
    public IdentityRegisterRes register(IdentityCustomSaveReq req) {
        throw unsupported("register");
    }

    @Override
    public void delete(Long id) {
        throw unsupported("delete");
    }

    @Override
    public void saveByAccount(AccountReq req) {
        throw unsupported("saveByAccount");
    }

    @Override
    public SupplierVO getById(Long id) {
        throw unsupported("getById");
    }

    @Override
    public List<SupplierVO> listByIds(List<Long> ids) {
        throw unsupported("listByIds");
    }

    @Override
    public List<Long> listIds() {
        throw unsupported("listIds");
    }

    @Override
    public void submitAudit(Long id, CompanyInfoVO companyInfo) {
        throw unsupported("submitAudit");
    }

    @Override
    public void auditPass(Long id) {
        throw unsupported("auditPass");
    }

    @Override
    public void auditFail(Long id, String reason) {
        throw unsupported("auditFail");
    }

    @Override
    public Page<SupplierAuditRes> auditPage(SupplierQuery query) {
        throw unsupported("auditPage");
    }

    @Override
    public SupplierAuditRes auditDetail(Long id) {
        throw unsupported("auditDetail");
    }

    @Override
    public void promisePaySubmitAudit(Long id) {
        throw unsupported("promisePaySubmitAudit");
    }

    @Override
    public void promisePayAuditSuccess(Long id, Money amount) {
        throw unsupported("promisePayAuditSuccess");
    }

    @Override
    public void promisePayAuditFail(Long id) {
        throw unsupported("promisePayAuditFail");
    }

    @Override
    public List<SettlementConfigOutVO> listSettlementConfigs(List<Long> ids) {
        throw unsupported("listSettlementConfigs");
    }

    @Override
    public Page<SupplierVO> page(SupplierRpcQuery query) {
        throw unsupported("page");
    }

    private UnsupportedOperationException unsupported(String operation) {
        return new UnsupportedOperationException(support() + " 不支持 " + operation);
    }
}
