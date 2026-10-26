package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.BrandDO;
import com.newzkl.platform.base.biz.goods.model.goods.query.brand.BrandPageQuery;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 品牌
 *
 * @author fang
 */
@Mapper
public interface BrandDAO extends BaseMapper<BrandDO> {

    /**
     * 构建品牌通用查询条件
     *
     * <p>主键集合 {@link BrandPageQuery#getIdList()} 同时承载旧 {@code getLwByIdList}
     * 的删除定位口径: 单元素时按等值、多元素时按 in, 空集合不产生条件。</p>
     *
     * @param query 查询参数
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<BrandDO> getLw(BrandPageQuery query) {
        return new BaseLambdaQueryWrapper<>(BrandDO.class)
                .notEmptyIn(BrandDO::getId, query.getIdList())
                .notEmptyLike(BrandDO::getName, query.getName())
                .findInSet(BrandDO::getCategoryIdList,
                        query.getCategoryId() == null ? null : String.valueOf(query.getCategoryId()))
                ;
    }

}
