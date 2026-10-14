package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ArticleCategoryRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.ArticleCategoryDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.ArticleCategoryDO;
import com.newzkl.platform.base.biz.content.model.articlecategory.entity.ArticleCategory;
import com.newzkl.platform.base.biz.content.model.articlecategory.query.ArticleCategoryPageQuery;
import com.newzkl.platform.base.biz.content.model.articlecategory.req.ArticleCategoryReq;
import com.newzkl.platform.base.biz.content.model.articlecategory.res.ArticleCategoryRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 文章分类仓储实现
 *
 * <p>迁移自旧 {@code com.zkl.scm.admin.infrastructure.repository.ArticleCategoryRepositoryImpl}</p>
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class ArticleCategoryRepositoryImpl implements ArticleCategoryRepository {

    private final ArticleCategoryDAO articleCategoryDAO;

    @Override
    public Page<ArticleCategoryRes> getCategoryPage(ArticleCategoryPageQuery query) {
        Page<ArticleCategoryDO> page = articleCategoryDAO.selectPage(RepositorySupport.page(query),
                new BaseLambdaQueryWrapper<ArticleCategoryDO>()
                        .notEmptyLike(ArticleCategoryDO::getName, query.getName())
                        .notEmptyEq(ArticleCategoryDO::getIsEnabled, query.getIsEnabled())
                        .likeList(ArticleCategoryDO::getRecommendGroups, query.getRecommendGroups())
                        .orderByAsc(ArticleCategoryDO::getSort)
                        .orderByDesc(ArticleCategoryDO::getCreateTime));
        return TransferUtils.transferPage(page, ArticleCategoryRes.class);
    }

    @Override
    public ArticleCategory getById(Long id) {
        return TransferUtils.transfer(articleCategoryDAO.selectById(id), ArticleCategory::new);
    }

    @Override
    public ArticleCategoryRes getResById(Long id) {
        return TransferUtils.transfer(articleCategoryDAO.selectById(id), ArticleCategoryRes::new);
    }

    @Override
    public List<ArticleCategory> getByIdList(List<Long> idList) {
        return TransferUtils.transfers(articleCategoryDAO.selectByIds(idList), ArticleCategory::new);
    }

    @Override
    public void save(ArticleCategoryReq req) {
        articleCategoryDAO.insert(TransferUtils.transfer(req, ArticleCategoryDO::new));
    }

    @Override
    public void update(ArticleCategoryReq req) {
        articleCategoryDAO.updateById(TransferUtils.transfer(req, ArticleCategoryDO::new));
    }

    @Override
    public void delete(Long id) {
        articleCategoryDAO.deleteById(id);
    }

    @Override
    public void updateArticleCount(Long id, Integer num) {
        articleCategoryDAO.update(new LambdaUpdateWrapper<ArticleCategoryDO>()
                .setSql(" article_count = article_count + (" + num + ")")
                .eq(ArticleCategoryDO::getId, id));
    }
}
