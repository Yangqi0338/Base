package com.newzkl.platform.base.biz.ai.facade;

import com.newzkl.platform.base.biz.ai.facade.model.AiCompletionReq;
import com.newzkl.platform.base.biz.ai.facade.model.AiCompletionRes;
import com.newzkl.platform.base.biz.ai.facade.model.BiQueryFacadeReq;
import com.newzkl.platform.base.biz.ai.facade.model.BiQueryFacadeRes;
import com.newzkl.platform.base.biz.ai.facade.model.VectorSearchReq;
import com.newzkl.platform.base.biz.ai.facade.model.VectorSearchRes;

import java.util.List;

/**
 * AI 域对外契约（inbound provider）
 *
 * <p>供其他域（biz-goods / biz-order / biz-market 等）调用 AI 能力。
 * 只使用 JDK 类型 + facade/model，物理上不引用 biz-ai-model / core-ai。</p>
 *
 * @author KC
 */
public interface AiFacade {

    /**
     * AI 对话补全（非流式，用于后台任务 / API 调用）
     *
     * @param req 包含消息 + 身份 + 账号
     * @return AI 回复
     */
    AiCompletionRes completion(AiCompletionReq req);

    /**
     * BI 数据查询（跨域调用，用于定时任务 / 报表聚合等场景）
     *
     * @param req 查询条件（className + 字段 + 过滤 + 分组）
     * @return 查询结果
     */
    BiQueryFacadeRes biQuery(BiQueryFacadeReq req);

    /**
     * 商品向量检索（跨域调用，用于选品推荐 / 相似商品等场景）
     *
     * @param req 查询文本 + topK + 可选过滤条件
     * @return 匹配结果（商品 ID + 相似度 + 元数据）
     */
    List<VectorSearchRes> vectorSearch(VectorSearchReq req);
}
