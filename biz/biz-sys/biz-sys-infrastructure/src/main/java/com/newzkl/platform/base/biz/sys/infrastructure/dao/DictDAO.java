package com.newzkl.platform.base.biz.sys.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.sys.infrastructure.entity.DictDO;
import com.newzkl.platform.base.biz.sys.model.dict.query.DictQuery;
import org.apache.ibatis.annotations.Mapper;

/**
 * 字典 DAO
 *
 * @author fang
 */
@Mapper
public interface DictDAO extends BaseMapper<DictDO> {

    /**
     * 构建字典查询条件
     *
     * @param dictQuery 字典查询
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<DictDO> getLw(DictQuery dictQuery) {
        BaseLambdaQueryWrapper<DictDO> wrapper = new BaseLambdaQueryWrapper<DictDO>()
                .notEmptyIn(DictDO::getId, dictQuery.getIdList())
                .notEmptyEq(DictDO::getCode, dictQuery.getCode());
        wrapper.orderBy(dictQuery);
        return wrapper;
    }

    /**
     * 按主键构建加锁查询条件
     *
     * @param id 字典主键
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<DictDO> getLwByIdForUpdate(Long id) {
        BaseLambdaQueryWrapper<DictDO> wrapper = new BaseLambdaQueryWrapper<>(DictDO.class);
        wrapper.eq(DictDO::getId, id)
                .last("for update");
        return wrapper;
    }

    /**
     * 按字典编码构建加锁查询条件
     *
     * @param code 字典编码
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<DictDO> getLwByCodeForUpdate(Long code) {
        BaseLambdaQueryWrapper<DictDO> wrapper = new BaseLambdaQueryWrapper<>(DictDO.class);
        wrapper.eq(DictDO::getCode, code)
                .last("for update");
        return wrapper;
    }
}
