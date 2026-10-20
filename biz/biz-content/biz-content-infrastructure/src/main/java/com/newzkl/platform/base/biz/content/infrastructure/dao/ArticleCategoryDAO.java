package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.ArticleCategoryDO;
import com.newzkl.platform.base.biz.content.model.articlecategory.query.ArticleCategoryPageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 文章分类 DAO
 *
 * <p>迁移自旧 {@code com.zkl.scm.admin.infrastructure.dao.ArticleCategoryDAO}(纯 MyBatis-Plus, 无自定义 XML)。
 * 类名加 {@code Content} 域前缀以规避跨域 mapper bean 重名。</p>
 *
 * @author KC
 */
@Mapper
@Repository
public interface ArticleCategoryDAO extends BaseMapper<ArticleCategoryDO> {

    /**
     * 构建文章分类查询条件
     *
     * <p>原 {@code getLwByPage}、{@code getLwById} 与 {@code getLwByIdList} 的条件已并入
     * {@link ArticleCategoryPageQuery}: 分类名称、启用状态、推荐人群、主键、主键集合为空时不追加条件;
     * 排序值升序、创建时间倒序由 {@link ArticleCategoryPageQuery#getOrderBySortAndCreateTime()}
     * 显式开启, 主键定位(更新)与按集合查询维持原无排序语义。</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<ArticleCategoryDO> getLw(ArticleCategoryPageQuery query) {
        BaseLambdaQueryWrapper<ArticleCategoryDO> wrapper = new BaseLambdaQueryWrapper<>(ArticleCategoryDO.class);
        wrapper.notEmptyLike(ArticleCategoryDO::getName, query.getName());
        wrapper.notEmptyEq(ArticleCategoryDO::getIsEnabled, query.getIsEnabled());
        wrapper.likeList(ArticleCategoryDO::getRecommendGroups, query.getRecommendGroups());
        wrapper.notEmptyEq(ArticleCategoryDO::getId, query.getId());
        wrapper.notEmptyIn(ArticleCategoryDO::getId, query.getIdList());
        if (Boolean.TRUE.equals(query.getOrderBySortAndCreateTime())) {
            wrapper.orderByAsc(ArticleCategoryDO::getSort);
            wrapper.orderByDesc(ArticleCategoryDO::getCreateTime);
        }
        return wrapper;
    }
}
