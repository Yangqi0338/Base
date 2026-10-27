package com.newzkl.platform.base.biz.account.domain.repository;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.model.req.SupplierQuery;
import com.newzkl.platform.base.biz.account.model.vo.SupplierAccountVO;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;

import java.util.List;

/**
 * 供应商
 *
 * @author fang
 */
public interface SupplierRepository {

    Long supplierSave(SupplierVO supplier);

    int supplierEdit(SupplierVO supplier);

    /**
     * 按期望状态条件更新 (CAS)
     *
     * <p>仅当库中当前 {@code state} 等于 {@code expectState} 时写入, 用于审核态流转防并发双写
     * (先读后写无 CAS 时, 两个并发请求都能通过状态校验并各写一次)。{@code null} 字段不更新,
     * 是否清空审批拒绝原因由 {@code clearAuditRefuseReason} 单独控制 —— 空值不会被普通
     * {@code updateById} 写入, 故清空必须显式置列 {@code NULL}。</p>
     *
     * @param supplier              待更新字段 (id 必填)
     * @param expectState           期望的当前入驻状态
     * @param clearAuditRefuseReason 是否同时清空审批拒绝原因
     * @return 受影响行数, 0 表示状态已被其他请求流转
     */
    int supplierEditCas(SupplierVO supplier, SupplierEnum.State expectState, boolean clearAuditRefuseReason);

    int supplierDelete(List<Long> supplierIdList);

    void supplierEdit(List<EditColumnVO> columnList, Long id);

    SupplierVO supplier(Long supplierId);

    List<Long> idByQuery(SupplierQuery supplierQuery);

    /**
     * 分页列表
     */
    Page<SupplierVO> pageList(SupplierQuery supplierQuery);

    /**
     * 任意返回参的分页列表
     */
    <T> Page<T> pageObj(SupplierQuery supplierQuery, Class<T> clazz);

    /**
     * 带账户信息的分页列表
     */
    Page<SupplierAccountVO> pageListWithAccount(SupplierQuery query);

    SettlementConfigVO getSettlementConfig(Long accountId);

    /**
     * 账期配置整对象替换落库
     *
     * <p>不走 updateById 的 JSON_MERGE_PATCH 合并更新: 合并补丁对缺省成员保留旧值,
     * 「切回不限转出/每月固定/订单完成」等置空场景永远清不掉, periodInfo 回显读回旧值。
     * 本方法以空对象为底全量覆盖, 库内 JSON 即本次提交的完整快照</p>
     *
     * @param supplierId 供应商 (账号) ID
     * @param config     本次提交的完整账期配置
     */
    void replacePeriodSetConfig(Long supplierId, SettlementConfigVO config);

    Long selectCount(SupplierQuery query);

    /**
     * 按主键批量查供应商身份行
     *
     * @param idList 供应商 (账号) ID 列表
     * @return 供应商视图列表, 无则空列表
     */
    List<SupplierVO> listByIdList(List<Long> idList);
}
