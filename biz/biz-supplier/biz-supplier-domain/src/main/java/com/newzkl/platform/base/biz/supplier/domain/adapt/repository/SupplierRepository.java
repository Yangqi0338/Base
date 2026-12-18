package com.newzkl.platform.base.biz.supplier.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.base.biz.supplier.model.query.SupplierQuery;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;

import java.util.List;

/**
 * 供应商仓储
 *
 * <p>只收/发 DTO，不对外暴露 DO。租户隔离由入口层统一处理，仓储不感知租户。</p>
 *
 * @author KC
 */
public interface SupplierRepository {

    /**
     * 保存供应商
     *
     * @param supplier 供应商 DTO
     */
    void save(SupplierDTO supplier);

    /**
     * 更新供应商
     *
     * @param supplier 供应商 DTO
     * @return 影响行数
     */
    int edit(SupplierDTO supplier);

    /**
     * 按状态更新供应商 (CAS)
     *
     * @param supplier              待更新字段
     * @param expectState           期望的当前状态
     * @param clearAuditRefuseReason 是否清空拒绝原因
     * @return 影响行数
     */
    int editCas(SupplierDTO supplier, SupplierEnum.State expectState, boolean clearAuditRefuseReason);

    /**
     * 删除供应商（逻辑删除）
     *
     * @param accountId 供应商账号 ID
     */
    void delete(Long accountId);

    /**
     * 查询当前租户下的供应商账号 ID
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
     * @return 供应商 DTO，找不到返回 null
     */
    SupplierDTO getById(Long id);

    /**
     * 按查询条件分页
     *
     * @param query 查询条件
     * @return 供应商分页
     */
    Page<SupplierDTO> page(SupplierQuery query);
}
