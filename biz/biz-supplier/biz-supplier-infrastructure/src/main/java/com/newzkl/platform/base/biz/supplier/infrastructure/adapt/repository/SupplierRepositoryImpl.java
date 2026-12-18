package com.newzkl.platform.base.biz.supplier.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.supplier.domain.adapt.repository.SupplierRepository;
import com.newzkl.platform.base.biz.supplier.infrastructure.dao.SupplierDAO;
import com.newzkl.platform.base.biz.supplier.infrastructure.entity.SupplierDO;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.base.biz.supplier.model.query.SupplierQuery;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 供应商仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class SupplierRepositoryImpl implements SupplierRepository {

    private final SupplierDAO supplierDAO;

    @Override
    public void save(SupplierDTO supplier) {
        SupplierDO supplierDO = TransferUtils.transfer(supplier, SupplierDO.class);
        supplierDAO.insert(supplierDO);
        supplier.setId(supplierDO.getId());
    }

    @Override
    public int edit(SupplierDTO supplier) {
        SupplierDO supplierDO = TransferUtils.transfer(supplier, SupplierDO.class);
        return supplierDAO.updateById(supplierDO);
    }

    @Override
    public int editCas(SupplierDTO supplier, SupplierEnum.State expectState, boolean clearAuditRefuseReason) {
        SupplierDO supplierDO = TransferUtils.transfer(supplier, SupplierDO.class);
        LambdaUpdateWrapper<SupplierDO> wrapper = Wrappers.<SupplierDO>lambdaUpdate()
                .eq(SupplierDO::getId, supplier.getId())
                .eq(SupplierDO::getState, expectState);
        if (clearAuditRefuseReason) {
            wrapper.set(SupplierDO::getAuditRefuseReason, null);
        }
        return supplierDAO.update(supplierDO, wrapper);
    }

    @Override
    public void delete(Long accountId) {
        supplierDAO.deleteById(accountId);
    }

    @Override
    public List<Long> listIds() {
        return supplierDAO.selectIds();
    }

    @Override
    public List<SupplierDTO> listByIds(List<Long> idList) {
        if (idList == null || idList.isEmpty()) {
            return List.of();
        }
        SupplierQuery query = new SupplierQuery();
        query.setIdList(idList);
        return supplierDAO.selectList(supplierDAO.getLw(query)).stream()
                .map(item -> TransferUtils.transfer(item, SupplierDTO.class))
                .toList();
    }

    @Override
    public SupplierDTO getById(Long id) {
        SupplierDO supplierDO = supplierDAO.selectById(id);
        return TransferUtils.transfer(supplierDO, SupplierDTO.class);
    }

    @Override
    public Page<SupplierDTO> page(SupplierQuery query) {
        Page<SupplierDO> source = supplierDAO.selectPage(
                RepositorySupport.page(query), supplierDAO.getLw(query));
        return toDtoPage(source);
    }

    private Page<SupplierDTO> toDtoPage(Page<SupplierDO> source) {
        Page<SupplierDTO> target = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        target.setRecords(source.getRecords().stream()
                .map(item -> TransferUtils.transfer(item, SupplierDTO.class))
                .toList());
        return target;
    }
}
