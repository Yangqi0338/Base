package com.newzkl.platform.base.biz.auth.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.auth.infrastructure.entity.PermissionDO;
import com.newzkl.platform.base.biz.auth.model.permission.req.PermissionQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限 DAO
 *
 * <p>原 {@code getLw(client, type)} / {@code getLwByClientAndCode} / {@code getLwByCodes} 三个条件方法
 * 已收敛为单个 {@link #getLw(PermissionQuery)}: 端、类型、单编码与编码集合均由查询对象携带;
 * 排序统一按 {@code sort} 升序(按编码集合查询由无条件变为确定顺序, 行集不变)。</p>
 *
 * @author KC
 */
@Mapper
public interface PermissionDAO extends BaseMapper<PermissionDO> {

    /**
     * 按端、类型、主键集合、编码与编码集合构建权限查询条件, 按排序升序
     *
     * @param query 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<PermissionDO> getLw(PermissionQuery query) {
        BaseLambdaQueryWrapper<PermissionDO> wrapper = new BaseLambdaQueryWrapper<PermissionDO>()
                .notNullEq(PermissionDO::getClient, query.getClient())
                .notNullEq(PermissionDO::getType, query.getType())
                .notEmptyIn(PermissionDO::getId, query.getIdList())
                .notEmptyIn(PermissionDO::getCode, query.getCodeList());
        wrapper.orderByAsc(PermissionDO::getSort);
        wrapper.orderBy(query);
        return wrapper;
    }
}
