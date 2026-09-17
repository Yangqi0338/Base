package com.newzkl.platform.base.biz.ai.infrastructure.selection;

import com.newzkl.platform.base.biz.ai.domain.selection.SelectionDomain;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionChatReq;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionChatRes;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

/**
 * 选品助手 Domain 实现
 *
 * <p>Agent 流程：解析需求 → 向量检索商品 → 综合推荐</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SelectionDomainImpl implements SelectionDomain {

    private static final String COLLECTION = "spu_posts";
    private static final String SYSTEM_PROMPT = """
            你是渠道商选品助手，帮助渠道商根据需求推荐合适的商品。
            
            你的能力：
            1. 理解用户的选品需求（品类、人群、价格区间、风格等）
            2. 从商品库中检索匹配的商品
            3. 综合分析并推荐，给出推荐理由
            
            回复格式：
            - 先简要分析用户需求
            - 列出推荐商品（标题 + 分类 + 推荐理由）
            - 最后给出选品建议
            """;

    private final AiChatGateway aiChatGateway;
    private final VectorStoreGateway vectorStoreGateway;

    @Override
    public Flux<String> chatStream(SelectionChatReq req) {
        // 1. 向量检索相关商品
        List<VectorStoreGateway.VectorSearchResult> results = searchProducts(req.getMessage());

        // 2. 构建上下文（系统提示词 + 检索结果 + 用户消息）
        List<AiChatMessage> messages = buildMessages(req, results);

        // 3. 调用 AI 流式对话
        AiChatRequest aiReq = AiChatRequest.of(messages);
        return aiChatGateway.stream(aiReq)
                .map(chunk -> chunk.content() != null ? chunk.content() : "");
    }

    @Override
    public SelectionChatRes chat(SelectionChatReq req) {
        // 1. 向量检索相关商品
        List<VectorStoreGateway.VectorSearchResult> results = searchProducts(req.getMessage());

        // 2. 构建上下文
        List<AiChatMessage> messages = buildMessages(req, results);

        // 3. 调用 AI 非流式对话
        AiChatRequest aiReq = AiChatRequest.of(messages);
        String reply = aiChatGateway.complete(aiReq);

        // 4. 构建响应
        SelectionChatRes res = new SelectionChatRes();
        res.setReply(reply);
        res.setProducts(toRecommendedProducts(results));
        return res;
    }

    /**
     * 向量检索商品
     */
    private List<VectorStoreGateway.VectorSearchResult> searchProducts(String query) {
        try {
            return vectorStoreGateway.search(COLLECTION, query, 5);
        } catch (Exception e) {
            log.warn("向量检索失败，返回空结果: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * 构建对话消息列表
     */
    private List<AiChatMessage> buildMessages(SelectionChatReq req,
                                               List<VectorStoreGateway.VectorSearchResult> results) {
        List<AiChatMessage> messages = new ArrayList<>();

        // 系统提示词（注入检索结果）
        String systemPrompt = SYSTEM_PROMPT;
        if (!results.isEmpty()) {
            systemPrompt += "\n\n以下是商品库中与用户需求相关的商品：\n";
            for (int i = 0; i < results.size(); i++) {
                VectorStoreGateway.VectorSearchResult r = results.get(i);
                systemPrompt += String.format("%d. [%s] %s (相似度: %.2f)\n",
                        i + 1, r.metadata().get("category"), r.content(),
                        r.score());
            }
        }
        messages.add(new AiChatMessage(AiChatRole.SYSTEM, systemPrompt));

        // 对话历史
        if (req.getHistory() != null) {
            for (SelectionChatReq.ChatMessage msg : req.getHistory()) {
                AiChatRole role = "user".equals(msg.getRole()) ? AiChatRole.USER : AiChatRole.ASSISTANT;
                messages.add(new AiChatMessage(role, msg.getContent()));
            }
        }

        // 当前用户消息
        messages.add(new AiChatMessage(AiChatRole.USER, req.getMessage()));

        return messages;
    }

    /**
     * 向量检索结果 → 推荐商品
     */
    private List<SelectionChatRes.RecommendedProduct> toRecommendedProducts(
            List<VectorStoreGateway.VectorSearchResult> results) {
        return results.stream().map(r -> {
            SelectionChatRes.RecommendedProduct p = new SelectionChatRes.RecommendedProduct();
            p.setSpuId(Long.parseLong(r.id()));
            p.setTitle(r.content().length() > 50 ? r.content().substring(0, 50) + "..." : r.content());
            p.setCategoryName((String) r.metadata().get("category"));
            p.setScore(r.score());
            return p;
        }).toList();
    }
}