package com.newzkl.platform.base.biz.store.infrastructure.dao;

import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreCategoryDO;
import com.newzkl.platform.base.biz.store.model.query.StoreCategoryQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.MyBatisPlusBaseDao;

/**
 * 门店分类 (store_category)表数据库访问层
 *
 * @author kc
 * @since 2026-01-27 11:21:02
 */
public interface StoreCategoryDAO extends MyBatisPlusBaseDao<StoreCategoryDO, Long> {

    /**
     * 构建门店分类通用查询条件
     *
     * @param query 查询参数
     * @return 查询条件，恒非 null
     */
    default BaseLambdaQueryWrapper<StoreCategoryDO> getLw(StoreCategoryQuery query) {
        BaseLambdaQueryWrapper<StoreCategoryDO> wrapper = new BaseLambdaQueryWrapper<>(StoreCategoryDO.class);
        wrapper.notEmptyIn(StoreCategoryDO::getId, query.getIdList());
        wrapper.notEmptyLike(StoreCategoryDO::getName, query.getName());
        wrapper.doBetween(StoreCategoryDO::getCreateTime, query.getCreateStartTime(), query.getCreateEndTime());
        wrapper.orderBy(query);
        return wrapper;
    }

}
