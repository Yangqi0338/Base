package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ArticleRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.ArticleDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.ArticleDO;
import com.newzkl.platform.base.biz.content.model.article.query.ArticlePageQuery;
import com.newzkl.platform.base.biz.content.model.article.query.ArticleQuery;
import com.newzkl.platform.base.biz.content.model.article.req.ArticleReq;
import com.newzkl.platform.base.biz.content.model.article.res.ArticleRes;
import com.newzkl.platform.base.biz.content.model.article.vo.ArticleVO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.dto.AccountVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 文章仓储实现
 *
 * <p>迁移自旧 {@code com.zkl.scm.admin.infrastructure.repository.ArticleRepositoryImpl}。
 * 旧 {@code query.getPage()} 分页壳换为 {@code RepositorySupport.page(query)},
 * 出参壳换为 {@code ContentPage}。</p>
 *
 * <p>查询条件一律由 {@link ArticleDAO} 的 default getLw 方法构建</p>
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class ArticleRepositoryImpl extends RepositorySupport implements ArticleRepository {

    private final ArticleDAO articleDAO;

    @Override
    public void save(ArticleReq req) {
        ArticleDO articleDO = TransferUtils.transfer(req, ArticleDO.class);
        AccountVO accountVO = new AccountVO();
        accountVO.setId(req.getIssuerId());
        accountVO.setName(req.getIssuerName());
        articleDO.setIssuer(accountVO);
        articleDAO.insert(articleDO);
    }

    @Override
    public void deleteById(Long id) {
        articleDAO.deleteById(id);
    }

    @Override
    public void update(ArticleReq req) {
        ArticleDO articleDO = TransferUtils.transfer(req, ArticleDO::new);
        AccountVO accountVO = new AccountVO();
        accountVO.setId(req.getIssuerId());
        accountVO.setName(req.getIssuerName());
        articleDO.setIssuer(accountVO);
        articleDAO.updateById(articleDO);
    }

    @Override
    public Page<ArticleRes> getArticlePage(ArticlePageQuery query) {
        // 分页固定按创建时间倒序, 原 getLwByPage 内排序改由查询对象标记表达
        query.setOrderByCreateTimeDesc(true);
        Page<ArticleDO> page = articleDAO.selectPage(RepositorySupport.page(query), articleDAO.getLw(query));
        return TransferUtils.transferPage(page, ArticleRes.class);
    }

    @Override
    public List<ArticleVO> getArticleList(ArticleQuery query) {
        ArticlePageQuery pageQuery = new ArticlePageQuery();
        pageQuery.setTitle(query.getTitle());
        pageQuery.setCategoryId(query.getCategoryId());
        // 原 getLw(ArticleQuery) 固定只取可见文章并按创建时间倒序
        pageQuery.setIsVisible(1);
        pageQuery.setOrderByCreateTimeDesc(true);
        return TransferUtils.transfers(articleDAO.selectList(articleDAO.getLw(pageQuery)), ArticleVO::new);
    }

    @Override
    public ArticleRes getArticleById(Long id) {
        return TransferUtils.transfer(articleDAO.selectById(id), ArticleRes.class);
    }

    @Override
    public long countVisibleArticles() {
        ArticlePageQuery query = new ArticlePageQuery();
        // 原 getLwByVisible 仅固定可见条件, 无排序
        query.setIsVisible(1);
        return articleDAO.selectCount(articleDAO.getLw(query));
    }

    @Override
    public List<ArticleVO> getRandomArticles(int limit) {
        return TransferUtils.transfers(articleDAO.selectList(articleDAO.getLwByRandom(limit)), ArticleVO::new);
    }
}
