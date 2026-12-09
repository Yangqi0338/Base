package com.newzkl.platform.base.biz.supplier.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.supplier.infrastructure.entity.SupplierDO;
import com.newzkl.platform.base.biz.supplier.model.query.SupplierQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 供应商 DAO
 *
 * <p>租户条件由入口层统一追加，本 DAO 只处理业务查询条件。</p>
 *
 * @author KC
 */
@Mapper
public interface SupplierDAO extends BaseMapper<SupplierDO> {

    /**
     * 构造供应商通用查询
     *
     * @param query 查询条件
     * @return 条件包装器
     */
    default BaseLambdaQueryWrapper<SupplierDO> getLw(SupplierQuery query) {
        BaseLambdaQueryWrapper<SupplierDO> wrapper = new BaseLambdaQueryWrapper<>(SupplierDO.class)
                .notEmptyIn(SupplierDO::getId, query.getIdList())
                .notEmptyEq(SupplierDO::getId, query.getId())
                .notEmptyLike(SupplierDO::getName, query.getName())
                .notEmptyLike(SupplierDO::getName, query.getCompanyName())
                .notEmptyIn(SupplierDO::getState, query.getStateList())
                .notEmptyIn(SupplierDO::getAuditState, query.getAuditStateList())
                .notEmptyEq(SupplierDO::getPromisePayState, query.getPromisePayState())
                .notEmptyEq(SupplierDO::getPeriodSetState, query.getPeriodSetState())
                .notEmptyEq(SupplierDO::getCompanyAreaCode, query.getCompanyAreaCode())
                .between(SupplierDO::getCreateTime, query.getCreateTime());
        if (query.getIndustryId() != null) {
            wrapper.apply("FIND_IN_SET({0}, IFNULL(industry_id_list, ''))", query.getIndustryId());
        }
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 查询当前租户下的供应商账号 ID
     *
     * @return 供应商账号 ID 列表
     */
    default List<Long> selectIds() {
        return selectList(new BaseLambdaQueryWrapper<>(SupplierDO.class).select(SupplierDO::getId))
                .stream()
                .map(SupplierDO::getId)
                .toList();
    }
}
