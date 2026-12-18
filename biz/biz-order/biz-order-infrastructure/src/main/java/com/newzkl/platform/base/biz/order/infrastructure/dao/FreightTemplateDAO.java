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

    /** 按 P 侧来源查本地模板，唯一键冲突后使用当前读，避免读到事务旧快照。 */
    default FreightTemplateDO findPlatformTemplate(Long sourceId, boolean currentRead) {
        var query = new BaseLambdaQueryWrapper<FreightTemplateDO>();
        query.eq(FreightTemplateDO::getPlatformTemplateId, sourceId).last(currentRead, "FOR UPDATE");
        return selectOne(query);
    }

    /**
     * 构建运费模板分页查询条件
     *
     * @param query 查询条件
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<FreightTemplateDO> getLw(FreightTemplateQuery query) {
        BaseLambdaQueryWrapper<FreightTemplateDO> wrapper = new BaseLambdaQueryWrapper<FreightTemplateDO>();
        wrapper.notEmptyEq(FreightTemplateDO::getAccountId, query.getAccountId());
        wrapper.notEmptyLike(FreightTemplateDO::getName, query.getName());
        wrapper.orderBy(query);
        return wrapper;
    }
}