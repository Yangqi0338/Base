package com.newzkl.platform.base.biz.store.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.store.model.store.query.StoreQuery;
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
     * 构建StoreDO的Lambda查询条件
     * 支持所有字段的动态查询
     *
     * @param query 门店查询对象
     * @return BaseLambdaQueryWrapper查询包装器
     */
    default BaseLambdaQueryWrapper<StoreDO> getLw(StoreQuery query) {
        BaseLambdaQueryWrapper<StoreDO> wrapper = new BaseLambdaQueryWrapper<StoreDO>()
                .notEmptyIn(StoreDO::getId, query.getIdList())
                .notNullEq(StoreDO::getChannelId, query.getChannelId())
                .notEmptyLike(StoreDO::getName, query.getName())
                .notNullEq(StoreDO::getCategoryId, query.getCategoryId());
        return wrapper;
    }

}