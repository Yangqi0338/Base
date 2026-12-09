package com.newzkl.platform.base.biz.account.domain.policy;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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

import java.util.List;

/**
 * 账号身份服务
 *
 * <p>由各身份策略实现注册、注销和身份专属业务，未支持的操作由基础策略拒绝</p>
 *
 * @author muc_fang
 */
public sealed interface IdentityService permits AbsIdentityPolicy {

    /**
     * 注册账号身份
     *
     * @param req 身份注册请求
     * @return 身份注册结果
     */
    IdentityRegisterRes register(IdentityCustomSaveReq req);

    /**
     * 删除身份记录并清理身份相关数据
     *
     * @param id 身份记录 ID
     */
    void delete(Long id);

    /**
     * 随账号资料变更更新身份信息
     *
     * @param req 账号修改请求
     */
    void saveByAccount(AccountReq req);

    /**
     * 为所属端的默认身份绑定超级管理员角色
     *
     * @param id 身份记录 ID
     */
    void autoBindDefaultSuperAdmin(Long id);

    /**
     * 按 ID 查询身份基础信息
     *
     * @param id 身份记录 ID
     * @return 身份基础信息，记录不存在时返回 null
     */
    SupplierVO getById(Long id);

    /**
     * 批量查询身份基础信息
     *
     * @param ids 身份记录 ID 列表
     * @return 身份基础信息列表
     */
    List<SupplierVO> listByIds(List<Long> ids);

    /**
     * 查询当前租户下的身份记录 ID
     *
     * @return 身份记录 ID 列表
     */
    List<Long> listIds();

    /**
     * 提交身份审核
     *
     * @param id          身份记录 ID
     * @param companyInfo 企业资质信息
     */
    void submitAudit(Long id, CompanyInfoVO companyInfo);

    /**
     * 通过身份审核
     *
     * @param id 身份记录 ID
     */
    void auditPass(Long id);

    /**
     * 拒绝身份审核
     *
     * @param id     身份记录 ID
     * @param reason 拒绝原因
     */
    void auditFail(Long id, String reason);

    /**
     * 分页查询身份审核记录
     *
     * @param query 查询条件
     * @return 审核分页
     */
    Page<SupplierAuditRes> auditPage(SupplierQuery query);

    /**
     * 查询身份审核详情
     *
     * @param id 身份记录 ID
     * @return 审核详情
     */
    SupplierAuditRes auditDetail(Long id);

    /**
     * 提交保证金审核
     *
     * @param id 身份记录 ID
     */
    void promisePaySubmitAudit(Long id);

    /**
     * 保证金审核通过回写
     *
     * @param id     身份记录 ID
     * @param amount 实缴金额
     */
    void promisePayAuditSuccess(Long id, Money amount);

    /**
     * 保证金审核拒绝回写
     *
     * @param id 身份记录 ID
     */
    void promisePayAuditFail(Long id);

    /**
     * 批量查询结算配置
     *
     * @param ids 身份记录 ID 列表
     * @return 结算配置列表
     */
    List<SettlementConfigOutVO> listSettlementConfigs(List<Long> ids);

    /**
     * 分页查询身份记录
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<SupplierVO> page(SupplierRpcQuery query);
}
