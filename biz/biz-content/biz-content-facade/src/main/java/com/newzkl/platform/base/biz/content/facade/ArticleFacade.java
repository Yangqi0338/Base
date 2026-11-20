package com.newzkl.platform.base.biz.content.facade;

import com.newzkl.platform.base.biz.content.facade.model.ArticleRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.ArticleRpcVO;

/**
 * 文章跨域服务
 *
 * @author KC
 */
public interface ArticleFacade {

    /**
     * 按ID读取文章
     *
     * <p>隐藏文章同样返回, 由调用方按 visible 判定是否可引用</p>
     *
     * @param query 查询入参(文章ID)
     * @return 文章视图, 文章不存在时返回 null
     */
    ArticleRpcVO getArticle(ArticleRpcQuery query);
}
