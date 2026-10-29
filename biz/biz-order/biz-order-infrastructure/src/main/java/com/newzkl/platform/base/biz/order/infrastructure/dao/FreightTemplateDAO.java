package com.newzkl.platform.base.biz.order.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.order.infrastructure.entity.FreightTemplateDO;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 运费模板 DAO
 *
 * @author KC
 */
@Mapper
@Repository
public interface FreightTemplateDAO extends BaseMapper<FreightTemplateDO> {

    /**
     * 构建运费模板分页查询条件
     *
     * @param query 查询条件
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<FreightTemplateDO> getLw(FreightTemplateQuery query) {
        BaseLambdaQueryWrapper<FreightTemplateDO> wrapper = new BaseLambdaQueryWrapper<FreightTemplateDO>();
        wrapper.eq(FreightTemplateDO::getDelFlag, 0);
        wrapper.eq(query.getAccountId() != null, FreightTemplateDO::getAccountId, query.getAccountId());
        wrapper.like(query.getName() != null, FreightTemplateDO::getName, query.getName());
        wrapper.orderByDesc(FreightTemplateDO::getCreateTime);
        wrapper.orderBy(query);
        return wrapper;
    }
}