package com.newzkl.platform.base.biz.account.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;
import com.newzkl.platform.base.biz.account.model.req.SupplierCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.req.SupplierQuery;
import com.newzkl.platform.base.biz.account.model.req.SupplierReq;
import com.newzkl.platform.base.biz.account.model.dto.SupplierDTO;
import com.newzkl.platform.base.biz.account.model.res.SupplierAuditRes;
import com.newzkl.platform.base.biz.account.model.res.SupplierRes;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.biz.account.model.vo.CompanyInfoVO;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;

import java.util.List;

/**
 * 供应商
 *
 * @author fang
 */
public interface SupplierClientDomain {

    Long supplierCustomSave(SupplierCustomSaveReq req);

    /**
 * 供应商修改
 *
 * @param id              供应商账号ID (与 supplier 主键同值)
 * @param supplierEditReq 供应商修改入参
 * @return 影响行数
 * @ext 主数据 supplier / 副数据 account
 */
    int supplierEdit(Long id, SupplierReq supplierEditReq);

    void supplierEdit(List<EditColumnVO> editColumnList, Long id);

    /**
     * 供应商视图
     *
     * <p>历史签名, 返回内部 {@link SupplierVO}(含派生 getter 与 facade 转换所需字段)。
     * 对外出参走 {@link #supplierBase} / {@link #supplierDetail}</p>
     *
     * @param supplierId 供应商账号ID
     * @return 供应商视图, 无则 null
     * @ext 主数据 supplier (无副数据)
     */
    SupplierVO supplier(Long supplierId);

    /**
 * 供应商纯净详情
 *
 * @param supplierId 供应商账号ID
 * @return 供应商纯净视图
 * @ext 主数据 supplier (无副数据)
 */
    SupplierDTO supplierBase(Long supplierId);

    /**
 * 供应商聚合详情
 *
 * @param supplierId 供应商账号ID
 * @return 供应商聚合视图
 * @ext 主数据 supplier / 副数据 account
 */
    SupplierRes supplierDetail(Long supplierId);

    /**
     * 提交供应商审核
     *
     * <p>供应商注册后补充企业资料提交审核: 写入企业信息 JSON 并置审核状态为待审核 (AUDITING)。
     * 审核数据直接落在 supplier 主数据。</p>
     *
     * @param accountId   供应商账号ID (与 supplier 主键同值)
     * @param companyInfo 企业资质信息
     */
    void supplierSubmitAudit(Long accountId, CompanyInfoVO companyInfo);

    /**
     * 供应商审核通过
     *
     * <p>从 supplier 主数据读取已提交的企业信息 JSON, 解析经营行业与企业名, 置状态为已入驻 (NORMAL)、
     * 审核状态为通过 (SUCCESS) 并写入入驻时间。</p>
     *
     * @param accountId 供应商账号ID
     */
    void supplierAuditPass(Long accountId);

    void auditFail(Long accountId, String lastRefuseReason);

    /**
 * 保证金流水提交后置供应商保证金审核中
 *
 * @param accountId 供应商账号ID
 */
    void promisePaySubmitAudit(Long accountId);

    /**
     * 保证金审核通过后回写供应商主数据
     *
     * <p>幂等保护
     * (已缴纳则直接返回), 置供应商为已入驻、保证金已缴、保证金审核通过并写入实缴金额。
     * 保证金流水与余额充值由 finance 域负责, 本方法只改 account 侧主数据</p>
     *
     * @param accountId        供应商账号ID
     * @param promisePayAmount 审核通过的实缴保证金金额
     */
    void promisePayAuditSuccess(Long accountId, Money promisePayAmount);

    /**
     * 保证金审核拒绝后回写供应商主数据
     *
     * <p>只置保证金审核态为未通过。拒绝原因归属保证金流水单
     * ({@code promise_flow.audit_refuse_reason}), 不写 {@code supplier.audit_refuse_reason} ——
     * 后者是供应商资质审核拒绝原因, 两者混写会让资质审核台/供应商详情误显保证金拒绝文案。
     * 供应商可经保证金流水查询接口读取拒绝原因后重新提交</p>
     *
     * @param accountId 供应商账号ID
     */
    void promisePayAuditFail(Long accountId);

    Money limitAmount(Long accountId);

    Page<SupplierRes> supplierPage(SupplierQuery supplierQuery);

    /**
 * 供应商审核分页
 *
 * @param supplierQuery 供应商查询条件
 * @return 审核出参分页
 */
    Page<SupplierAuditRes> supplierAuditPage(SupplierQuery supplierQuery);

    /**
     * 供应商审核详情
     *
     * <p>审核详情专用瘦出参, 字段口径同 {@link #supplierAuditPage}</p>
     *
     * @param supplierId 供应商账号主键
     * @return 审核出参
     */
    SupplierAuditRes supplierAuditDetail(Long supplierId);

    /**
     * 设置供应商账期
     *
     * <p>置 {@code periodSetState=ON} 并写入账期配置,
     * 随后触发入驻判定 (账期已设置 + 保证金已缴或配置为延迟缴纳 ⇒ 状态置入驻)。</p>
     *
     * @param id              供应商账号ID
     * @param periodSetConfig 账期配置 JSON
     */
    void periodSet(Long id, SettlementConfigVO periodSetConfig);

    /**
     * 设置供应商应付保证金金额
     *
     * <p>写入应付保证金与缴纳配置,
     * 随后触发入驻判定, 判定条件与 {@link SupplierClientDomain#periodSet} 一致。</p>
     *
     * @param id                     供应商账号ID
     * @param shouldPromisePayAmount 应付保证金金额
     * @param promisePayConfig       保证金缴纳配置
     */
    void shouldPromisePayAmountSet(Long id, Money shouldPromisePayAmount, SupplierEnum.PromisePayConfig promisePayConfig);

    /**
 * 追加供应商经营行业
 *
 * @param id             供应商账号ID
 * @param industryIdList 待追加的行业ID列表
 */
    void addIndustry(Long id, List<Long> industryIdList);
}
