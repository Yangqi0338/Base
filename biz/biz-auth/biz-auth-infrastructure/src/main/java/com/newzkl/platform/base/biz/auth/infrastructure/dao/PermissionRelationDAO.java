package com.newzkl.platform.base.biz.auth.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.auth.infrastructure.entity.PermissionRelationDO;
import com.newzkl.platform.base.biz.auth.model.permission.req.PermissionRelationQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限关系 DAO
 *
 * <p>原 {@code getLw(client, type, sources)} 与 {@code getLwByTarget(client, type, targets)} 两个条件方法
 * 已收敛为单个 {@link #getLw(PermissionRelationQuery)}: 来源集合与目标集合均由查询对象携带,
 * 为空时不追加对应 IN 条件。</p>
 *
 * @author KC
 */
@Mapper
public interface PermissionRelationDAO extends BaseMapper<PermissionRelationDO> {

    /**
     * 按端、关系类型、源对象集合与目标对象集合构建查询条件
     *
     * @param query 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<PermissionRelationDO> getLw(PermissionRelationQuery query) {
        BaseLambdaQueryWrapper<PermissionRelationDO> wrapper = new BaseLambdaQueryWrapper<>();
        wrapper.notNullEq(PermissionRelationDO::getClient, query.getClient())
                .notNullEq(PermissionRelationDO::getType, query.getType())
                .notEmptyIn(PermissionRelationDO::getSource, query.getSourceList())
                .notEmptyIn(PermissionRelationDO::getTarget, query.getTargetList());
        wrapper.orderBy(query);
        return wrapper;
    }
}
