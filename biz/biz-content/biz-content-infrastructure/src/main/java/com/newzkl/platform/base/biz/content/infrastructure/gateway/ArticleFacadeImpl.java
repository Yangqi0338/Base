package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.ArticleRepository;
import com.newzkl.platform.base.biz.content.facade.ArticleFacade;
import com.newzkl.platform.base.biz.content.facade.model.ArticleRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.ArticleRpcVO;
import com.newzkl.platform.base.biz.content.model.res.ArticleRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 文章跨域服务实现
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class ArticleFacadeImpl implements ArticleFacade {

    private final ArticleRepository articleRepository;

    @Override
    public ArticleRpcVO getArticle(ArticleRpcQuery query) {
        ArticleRes article = articleRepository.getArticleById(query.getId());
        if (article == null) {
            return null;
        }
        return TransferUtils.transfer(article, ArticleRpcVO.class,
                (src, dst) -> dst.setVisible(CommonEnum.YesOrNo.YES == src.getIsVisible()));
    }
}
