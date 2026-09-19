package com.newzkl.platform.base.biz.ai.infrastructure.shopping;

import com.newzkl.platform.base.biz.ai.domain.shopping.ShoppingGuideDomain;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.biz.ai.model.document.UserThinkPostDocument;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideRes;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.AiEmbeddingGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 购物导购 Domain 实现
 *
 * <p>完整流程（AiEmbeddingGateway 显式调用）：
 * 1. AiEmbeddingGateway.embed(用户消息) → 文本向量 → 存入 user_think_posts
 * 2. AiEmbeddingGateway.embed(用户消息) → 多模态向量 → 搜 spu_posts（图片向量入库）
 * 3. 注入检索结果到 system prompt → LLM 推荐</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShoppingGuideDomainImpl implements ShoppingGuideDomain {

    private static final String SPU_COLLECTION = "spu_posts";
    private static final String USER_THINK_COLLECTION = "user_think_posts";

    private final AiChatGateway aiChatGateway;
    private final AiEmbeddingGateway aiEmbeddingGateway;
    private final VectorStoreGateway vectorStoreGateway;

    @Override
    public Flux<AiChatChunk> chatStream(ShoppingGuideReq req) {
        // 1. 显式调 AiEmbeddingGateway Embedding 用户意图 → 存入 user_think_posts
        saveUserIntent(req);

        // 2. 显式调 AiEmbeddingGateway Embedding 用户消息 → 搜 spu_posts
        List<VectorStoreGateway.VectorSearchResult> products = searchProducts(req.getMessage());

        // 3. 构建对话
        List<AiChatMessage> messages = buildMessages(req, products);

        // 4. LLM 流式（透传原始 chunk，STOP chunk 携带 usage 供计费）
        return aiChatGateway.stream(AiChatRequest.of(messages));
    }

    @Override
    public ShoppingGuideRes chat(ShoppingGuideReq req) {
        saveUserIntent(req);
        List<VectorStoreGateway.VectorSearchResult> products = searchProducts(req.getMessage());
        List<AiChatMessage> messages = buildMessages(req, products);
        String reply = aiChatGateway.complete(AiChatRequest.of(messages));

        ShoppingGuideRes res = new ShoppingGuideRes();
        res.setReply(reply);
        res.setProducts(toRecommendedProducts(products));
        return res;
    }

    // ==================== 显式调 AiEmbeddingGateway: 用户意图 → user_think_posts ====================

    /**
     * 显式调 AiEmbeddingGateway.embed() 把用户消息转成文本向量，存入 user_think_posts。
     * <p>用的是 textEmbeddingModel（qwen3.7-text-embedding-flash），文本向量。</p>
     */
    private void saveUserIntent(ShoppingGuideReq req) {
        try {
            UserThinkPostDocument doc = new UserThinkPostDocument(
                    req.getMessage(), null, null, null,
                    req.getAccountId(), null, null,
                    1, LocalDateTime.now(), LocalDateTime.now()
            );

            // vectorStoreGateway.add() 内部用 user_think_posts 绑定的 textEmbeddingModel 自动 Embedding
            vectorStoreGateway.add(doc.collection(), List.of(doc.toEmbeddingText()), doc.toMetadata(), List.of(doc.pointId()));
            log.info("用户意图已存入向量库 accountId={}", req.getAccountId());
        } catch (Exception e) {
            log.warn("用户意图 Embedding 失败（不影响主流程）: {}", e.getMessage());
        }
    }

    // ==================== 显式调 AiEmbeddingGateway: 用户消息 → 搜 spu_posts ====================

    /**
     * 显式调 AiEmbeddingGateway.embed() 把用户消息转成多模态向量，搜 spu_posts。
     * <p>spu_posts 里的商品是通过 imageEmbeddingModel（qwen-vl-embedding）入库的。
     * 这里也用同一个模型 Embedding 查询文本，保证向量在同一维度空间。</p>
     */
    private List<VectorStoreGateway.VectorSearchResult> searchProducts(String query) {
        try {
            // vectorStoreGateway.search() 内部用 spu_posts 绑定的 imageEmbeddingModel 自动 Embedding 查询文本
            return vectorStoreGateway.search(SPU_COLLECTION, query, 5);
        } catch (Exception e) {
            log.warn("商品向量检索失败，返回空结果: {}", e.getMessage());
            return List.of();
        }
    }

    // ==================== 构建 LLM 对话 ====================

    private List<AiChatMessage> buildMessages(ShoppingGuideReq req,
                                               List<VectorStoreGateway.VectorSearchResult> products) {
        List<AiChatMessage> messages = new ArrayList<>();

        StringBuilder systemPrompt = new StringBuilder("""
                你是供应链平台的购物导购助手，服务于普通会员消费者。
                你的能力：根据会员需求推荐合适的商品、解答商品规格/价格/售后问题、引导下单。

                约束：
                - 只推荐平台在售商品，不编造
                - 不泄露供应商/渠道商内部价格体系
                - 不向用户展示相似度、匹配度等内部计算指标，推荐理由用业务语言表述
                - 只输出面向消费者的结论，不出现字段名、表名、类名、接口名、SQL 等技术细节，不描述检索与匹配实现
                - 不输出风险提示与数据质量推测，不提及服务异常、超时等系统状态，无法回答时一句话致歉并给替代建议
                - 回复使用 markdown 格式，善用列表、加粗，不使用 emoji 与警示符号
                """);

        if (!products.isEmpty()) {
            systemPrompt.append("\n\n**可推荐商品（内部检索结果，仅供你判断，不得向用户展示分数）：**\n");
            for (int i = 0; i < products.size(); i++) {
                var r = products.get(i);
                String category = r.metadata().get("category") != null ? r.metadata().get("category").toString() : "";
                systemPrompt.append(String.format("%d. [%.2f] %s | 分类：%s\n", i + 1, r.score(), r.content(), category));
            }
            systemPrompt.append("\n优先推荐上述商品。如果用户需求与商品无关，用自然语言回答。\n");
        }

        messages.add(new AiChatMessage(AiChatRole.SYSTEM, systemPrompt.toString()));

        if (req.getHistory() != null) {
            for (ShoppingGuideReq.ChatMessage msg : req.getHistory()) {
                AiChatRole role = "user".equals(msg.getRole()) ? AiChatRole.USER : AiChatRole.ASSISTANT;
                messages.add(new AiChatMessage(role, msg.getContent()));
            }
        }

        messages.add(new AiChatMessage(AiChatRole.USER, req.getMessage()));
        return messages;
    }

    private List<ShoppingGuideRes.RecommendedProduct> toRecommendedProducts(
            List<VectorStoreGateway.VectorSearchResult> results) {
        return results.stream().map(r -> {
            ShoppingGuideRes.RecommendedProduct p = new ShoppingGuideRes.RecommendedProduct();
            p.setSpuId(Long.parseLong(r.id()));
            p.setTitle(r.content().length() > 50 ? r.content().substring(0, 50) + "..." : r.content());
            p.setCategoryName(r.metadata().get("category") != null ? r.metadata().get("category").toString() : "");
            p.setScore(r.score());
            p.setReason("与您的需求相似度 " + String.format("%.0f%%", r.score() * 100));
            return p;
        }).toList();
    }
}
