package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.ArticleRepository;
import com.newzkl.platform.base.biz.content.facade.model.ArticleRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.ArticleRpcVO;
import com.newzkl.platform.base.biz.content.model.res.ArticleRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * {@code ArticleFacadeImpl} 文章跨域读取测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("文章跨域读取")
class ArticleFacadeImplTest {

    /** 文章ID */
    private static final Long ARTICLE_ID = 70001L;

    /** 文章仓储 */
    @Mock
    private ArticleRepository articleRepository;

    /** 被测文章跨域服务 */
    @InjectMocks
    private ArticleFacadeImpl articleFacade;

    @Test
    @DisplayName("可见文章返回标题正文封面且可见")
    void visibleArticle() {
        when(articleRepository.getArticleById(ARTICLE_ID)).thenReturn(article(CommonEnum.YesOrNo.YES));

        ArticleRpcVO vo = articleFacade.getArticle(ArticleRpcQuery.of(ARTICLE_ID));

        assertEquals(ARTICLE_ID, vo.getId());
        assertEquals("平台公告", vo.getTitle());
        assertEquals("<p>正文</p>", vo.getContent());
        assertEquals("https://cdn/cover.png", vo.getCoverImage());
        assertTrue(vo.getVisible());
    }

    @Test
    @DisplayName("隐藏文章返回不可见")
    void hiddenArticle() {
        when(articleRepository.getArticleById(ARTICLE_ID)).thenReturn(article(CommonEnum.YesOrNo.NO));

        ArticleRpcVO vo = articleFacade.getArticle(ArticleRpcQuery.of(ARTICLE_ID));

        assertFalse(vo.getVisible());
    }

    @Test
    @DisplayName("文章不存在返回null")
    void missingArticle() {
        when(articleRepository.getArticleById(ARTICLE_ID)).thenReturn(null);

        assertNull(articleFacade.getArticle(ArticleRpcQuery.of(ARTICLE_ID)));
    }

    private static ArticleRes article(CommonEnum.YesOrNo visible) {
        ArticleRes res = new ArticleRes();
        res.setId(ARTICLE_ID);
        res.setTitle("平台公告");
        res.setContent("<p>正文</p>");
        res.setCoverImage("https://cdn/cover.png");
        res.setIsVisible(visible);
        return res;
    }
}
