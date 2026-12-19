package com.newzkl.platform.base.biz.store.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
* 门店
* @author fang
*/
@Mapper
@Repository
public interface StoreDAO extends BaseMapper<StoreDO> {

    /**
     * 构建门店查询条件
     *
     * @param query 门店查询对象
     * @return 查询条件包装器
     */
    default BaseLambdaQueryWrapper<StoreDO> getLw(StoreQuery query) {
        BaseLambdaQueryWrapper<StoreDO> wrapper = new BaseLambdaQueryWrapper<StoreDO>()
                .notEmptyIn(StoreDO::getId, query.getIdList())
                .notEmptyIn(StoreDO::getChannelId, query.getChannelIdList())
                .notEmptyLike(StoreDO::getName, query.getName())
                .notNullEq(StoreDO::getCategoryId, query.getCategoryId());
        wrapper.orderBy(query);
        return wrapper;
    }

}
