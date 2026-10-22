package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ArticleCategoryRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.ArticleCategoryDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.ArticleCategoryDO;
import com.newzkl.platform.base.biz.content.model.articlecategory.entity.ArticleCategory;
import com.newzkl.platform.base.biz.content.model.articlecategory.query.ArticleCategoryPageQuery;
import com.newzkl.platform.base.biz.content.model.articlecategory.req.ArticleCategoryReq;
import com.newzkl.platform.base.biz.content.model.articlecategory.res.ArticleCategoryRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 文章分类仓储实现
 *
 * <p>迁移自旧 {@code com.zkl.scm.admin.infrastructure.repository.ArticleCategoryRepositoryImpl}</p>
 *
 * <p>查询条件一律由 {@link ArticleCategoryDAO} 的 default getLw 方法构建</p>
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class ArticleCategoryRepositoryImpl extends RepositorySupport implements ArticleCategoryRepository {

    private final ArticleCategoryDAO articleCategoryDAO;

    @Override
    public Page<ArticleCategoryRes> getCategoryPage(ArticleCategoryPageQuery query) {
        // 分页固定按排序值升序、创建时间倒序, 原 getLwByPage 内排序改由查询对象标记表达
        query.setOrderBySortAndCreateTime(true);
        Page<ArticleCategoryDO> page = articleCategoryDAO.selectPage(RepositorySupport.page(query),
                articleCategoryDAO.getLw(query));
        return TransferUtils.transferPage(page, ArticleCategoryRes.class);
    }

    @Override
    public ArticleCategory getById(Long id) {
        return TransferUtils.transfer(articleCategoryDAO.selectById(id), ArticleCategory.class);
    }

    @Override
    public ArticleCategoryRes getResById(Long id) {
        return TransferUtils.transfer(articleCategoryDAO.selectById(id), ArticleCategoryRes.class);
    }

    @Override
    public List<ArticleCategory> getByIdList(List<Long> idList) {
        ArticleCategoryPageQuery query = new ArticleCategoryPageQuery();
        query.setIdList(idList);
        return TransferUtils.transfers(articleCategoryDAO.selectList(articleCategoryDAO.getLw(query)),
                ArticleCategory::new);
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
        ArticleCategoryPageQuery query = new ArticleCategoryPageQuery();
        query.setId(id);
        articleCategoryDAO.update(null, articleCategoryDAO.getLw(query).toUpdate()
                .setSql(" article_count = article_count + (" + num + ")"));
    }
}
