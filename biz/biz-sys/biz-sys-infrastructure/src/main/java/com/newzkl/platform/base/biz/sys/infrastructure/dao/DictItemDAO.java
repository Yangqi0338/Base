package com.newzkl.platform.base.biz.sys.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.sys.infrastructure.entity.DictItemDO;
import com.newzkl.platform.base.biz.sys.model.dictitem.query.DictItemQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 字典条目 DAO
 *
 * @author KC
 */
@Mapper
public interface DictItemDAO extends BaseMapper<DictItemDO> {

    /**
     * 构建字典条目查询条件 (按 sort 升序)
     *
     * <p>原 {@code getLwByDictId} 的父字典 id 条件已并入 {@link DictItemQuery#getDictId()},
     * 为空时不产生条件; 排序逐字保留为 {@code sort} 升序。</p>
     *
     * @param query 查询参数
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<DictItemDO> getLw(DictItemQuery query) {
        BaseLambdaQueryWrapper<DictItemDO> lw = new BaseLambdaQueryWrapper<>(DictItemDO.class)
                .notNullEq(DictItemDO::getDictId, query.getDictId());
        lw.orderByAsc(DictItemDO::getSort);
        lw.orderBy(query);
        return lw;
    }
}
