package com.newzkl.platform.base.biz.sys.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
     * <p>原 {@code getLwByCode} 的编码条件已并入 {@link DictQuery#getCode()},
     * 为空时不产生条件, 行为与旧 {@code getLw} 一致。</p>
     *
     * @param dictQuery 字典查询
     * @return 查询条件
     */
    default LambdaQueryWrapper<DictDO> getLw(DictQuery dictQuery) {
        return new BaseLambdaQueryWrapper<DictDO>()
                .notEmptyIn(DictDO::getId, dictQuery.getIdList())
                .notEmptyEq(DictDO::getCode, dictQuery.getCode());
    }

    /**
     * 按主键构建加锁查询条件
     *
     * <p>保留独立方法, 不并入 {@link #getLw(DictQuery)}: 固定 {@code for update} 行锁修饰,
     * 通用查询不应默认加锁。</p>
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
     * <p>保留独立方法, 不并入 {@link #getLw(DictQuery)}: 固定 {@code for update} 行锁修饰,
     * 通用查询不应默认加锁。</p>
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
