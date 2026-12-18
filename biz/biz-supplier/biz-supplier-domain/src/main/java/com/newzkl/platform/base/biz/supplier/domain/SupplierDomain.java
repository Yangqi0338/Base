package com.newzkl.platform.base.biz.supplier.domain;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.base.biz.supplier.model.query.SupplierQuery;
import com.newzkl.platform.base.biz.supplier.model.req.SupplierReq;
import com.newzkl.platform.base.biz.supplier.model.res.SupplierRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;

import java.util.List;

/**
 * 供应商领域服务
 *
 * @author KC
 */
public interface SupplierDomain {

    /**
     * 注册供应商
     *
     * @param accountId 供应商账号 ID
     */
    void register(Long accountId);

    /**
     * 移除供应商数据
     *
     * @param accountId 供应商账号 ID
     */
    void delete(Long accountId);

    /**
     * 查询供应商账号 ID
     *
     * @return 供应商账号 ID 列表
     */
    List<Long> listIds();

    /**
     * 按账号 ID 批量查询供应商
     *
     * @param idList 供应商账号 ID 列表
     * @return 供应商 DTO 列表
     */
    List<SupplierDTO> listByIds(List<Long> idList);

    /**
     * 按账号 ID 查询供应商
     *
     * @param id 供应商账号 ID
     * @return 供应商 DTO
     */
    SupplierDTO getById(Long id);

    /**
     * 分页查询供应商
     *
     * @param pageNum  页码
     * @param pageSize 每页数量
     * @return 供应商分页
     */
    Page<SupplierDTO> page(int pageNum, int pageSize);

    /**
     * 供应商基础数据
     *
     * @param supplierId 供应商账号 ID
     * @return 供应商 DTO
     */
    SupplierDTO supplierBase(Long supplierId);

    /**
     * 修改供应商及账号基础信息
     *
     * @param supplierReq 供应商修改请求
     */
    void supplierEdit(SupplierReq supplierReq);

    /**
     * 查询供应商聚合详情
     *
     * @param supplierId 供应商账号 ID
     * @return 供应商聚合视图
     */
    SupplierRes supplierDetail(Long supplierId);

    /**
     * 提交供应商审核
     *
     * @param accountId   供应商账号 ID
     * @param companyInfo 企业基础信息
     */
    void supplierSubmitAudit(Long accountId, CompanyInfoVO companyInfo);

    /**
     * 供应商审核通过
     *
     * @param accountId 供应商账号 ID
     */
    void supplierAuditPass(Long accountId);

    /**
     * 供应商审核拒绝
     *
     * @param accountId 供应商账号 ID
     * @param reason    拒绝原因
     */
    void auditFail(Long accountId, String reason);

    /**
     * 供应商审核分页
     *
     * @param query 查询条件
     * @return 审核分页
     */
    Page<SupplierDTO> supplierAuditPage(SupplierQuery query);

    /**
     * 供应商审核详情
     *
     * @param supplierId 供应商账号 ID
     * @return 供应商 DTO
     */
    SupplierDTO supplierAuditDetail(Long supplierId);

    /**
     * 修改供应商数据
     *
     * @param supplier 供应商 DTO
     */
    void edit(SupplierDTO supplier);

    /**
     * 设置供应商账期
     *
     * @param id              供应商账号 ID
     * @param periodSetConfig 账期配置
     */
    void periodSet(Long id, SettlementConfigVO periodSetConfig);

    /**
     * 设置供应商应缴保证金
     *
     * @param id                     供应商账号 ID
     * @param shouldPromisePayAmount 应缴保证金金额
     * @param promisePayConfig       保证金缴纳方式
     */
    void shouldPromisePayAmountSet(Long id, Money shouldPromisePayAmount,
                                   SupplierEnum.PromisePayConfig promisePayConfig);

    /**
     * 追加供应商经营行业
     *
     * @param id             供应商账号 ID
     * @param industryIdList 待追加的行业 ID
     */
    void addIndustry(Long id, List<Long> industryIdList);

    /**
     * 保证金提交审核设置
     *
     * @param accountId 供应商账号 ID
     */
    void promisePaySubmitAudit(Long accountId);

    /**
     * 保证金审核通过回写
     *
     * @param accountId 供应商账号 ID
     * @param amount    实缴金额
     */
    void promisePayAuditSuccess(Long accountId, Money amount);

    /**
     * 保证金审核拒绝回写
     *
     * @param accountId 供应商账号 ID
     */
    void promisePayAuditFail(Long accountId);
}
