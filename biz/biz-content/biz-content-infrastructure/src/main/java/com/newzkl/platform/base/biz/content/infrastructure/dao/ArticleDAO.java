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
 * <p>迁移自旧 {@code com.zkl.scm.admin.infrastructure.dao.ArticleDAO}(纯 MyBatis-Plus, 无自定义 XML)。
 * 类名加 {@code Content} 域前缀以规避跨域 mapper bean 重名。</p>
 *
 * @author KC
 */
@Mapper
@Repository
public interface ArticleDAO extends BaseMapper<ArticleDO> {

    /**
     * 构建文章查询条件
     *
     * <p>原 {@code getLwByPage}、{@code getLw(ArticleQuery)} 与 {@code getLwByVisible} 的条件已并入
     * {@link ArticlePageQuery}: 标题、分类、创建时间区间为空时不追加条件;
     * 可见状态由调用方显式传入(列表/统计查询传 1, 分页不传);
     * 创建时间倒序由 {@link ArticlePageQuery#getOrderByCreateTimeDesc()} 显式开启,
     * 可见数量统计维持原无排序语义。</p>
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
        return wrapper;
    }

    /**
     * 构建随机文章查询条件 (仅查主键与标题)
     *
     * <p>保留独立方法, 不并入 {@link #getLw(ArticlePageQuery)}: 固定 {@code select} 指定列,
     * 并依赖 {@code ORDER BY RAND() LIMIT n} 固定 SQL 修饰, 通用查询不应默认限制列与随机排序。</p>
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
