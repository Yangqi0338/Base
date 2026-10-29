package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.ArticleDO;
import com.newzkl.platform.base.biz.content.model.article.query.ArticlePageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 文章 DAO
 *
 * @author KC
 */
@Mapper
@Repository
public interface ArticleDAO extends BaseMapper<ArticleDO> {

    /**
     * 构建文章查询条件
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<ArticleDO> getLw(ArticlePageQuery query) {
        BaseLambdaQueryWrapper<ArticleDO> wrapper = new BaseLambdaQueryWrapper<>(ArticleDO.class);
        wrapper.notEmptyLike(ArticleDO::getTitle, query.getTitle());
        wrapper.notEmptyEq(ArticleDO::getCategoryId, query.getCategoryId());
        wrapper.between(query.getCreateTimeL() != null && query.getCreateTimeR() != null,
                ArticleDO::getCreateTime, query.getCreateTimeL(), query.getCreateTimeR());
        wrapper.eq(query.getIsVisible() != null, ArticleDO::getIsVisible, query.getIsVisible());
        if (Boolean.TRUE.equals(query.getOrderByCreateTimeDesc())) {
            wrapper.orderByDesc(ArticleDO::getCreateTime);
        }
        wrapper.orderBy(query);
        return wrapper;
    }

    /**
     * 构建随机文章查询条件 (仅查主键与标题)
     *
     * @param limit 数量上限
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<ArticleDO> getLwByRandom(int limit) {
        BaseLambdaQueryWrapper<ArticleDO> wrapper = new BaseLambdaQueryWrapper<>(ArticleDO.class);
        wrapper.select(ArticleDO::getId, ArticleDO::getTitle)
                .eq(ArticleDO::getIsVisible, 1)
                .last("ORDER BY RAND() LIMIT " + limit);
        return wrapper;
    }
}
