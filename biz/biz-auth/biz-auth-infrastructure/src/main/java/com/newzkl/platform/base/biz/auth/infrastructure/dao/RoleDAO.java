package com.newzkl.platform.base.biz.auth.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.auth.infrastructure.entity.RoleDO;

import com.newzkl.platform.base.biz.auth.model.permission.req.RoleQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色 DAO
 *
 * <p>原 {@code getLwByClient} 与 {@code getLwByClientAndCode} 两个条件方法已收敛为单个
 * {@link #getLw(RoleQuery)}: 端由 {@code client} 携带, 编码由 {@code codeList} 携带(单值集合退化为等值);
 * 排序统一按 {@code sort} 升序、创建时间倒序(原按端/编码查询无排序, 行集不变)。</p>
 *
 * @author KC
 */
@Mapper
public interface RoleDAO extends BaseMapper<RoleDO> {

    /**
     * 构建角色查询条件
     *
     * @param query 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<RoleDO> getLw(RoleQuery query) {
        BaseLambdaQueryWrapper<RoleDO> wrapper = new BaseLambdaQueryWrapper<RoleDO>()
                .notNullEq(RoleDO::getClient, query.getClient())
                .notEmptyIn(RoleDO::getId, query.getIdList())
                .notEmptyIn(RoleDO::getCode, query.getCodeList())
                .likeList(query.getKeyword(), RoleDO::getName, RoleDO::getCode);
        wrapper.orderByAsc(RoleDO::getSort).orderByDesc(RoleDO::getCreateTime);
        wrapper.orderBy(query);
        return wrapper;
    }
}
