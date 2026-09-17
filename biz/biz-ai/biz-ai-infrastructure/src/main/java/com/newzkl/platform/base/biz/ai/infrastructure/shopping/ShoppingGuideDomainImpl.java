package com.newzkl.platform.base.biz.ai.infrastructure.shopping;

import com.newzkl.platform.base.biz.ai.domain.shopping.ShoppingGuideDomain;
import com.newzkl.platform.base.biz.ai.model.document.UserThinkPostDocument;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideReq;
import com.newzkl.platform.base.biz.ai.model.shopping.ShoppingGuideRes;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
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
 * <p>流程：
 * 1. Embedding 用户意图文本 → 存入 user_think_posts（后续选品推荐用）
 * 2. 用用户消息向量检索 spu_posts（匹配商品）
 * 3. 注入检索结果到系统提示词 → LLM 推荐
 * 4. 返回 markdown + 推荐商品列表</p>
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
    private final VectorStoreGateway vectorStoreGateway;

    @Override
    public Flux<String> chatStream(ShoppingGuideReq req) {
        // 1. Embedding 用户意图 → 存入 user_think_posts
        saveUserIntent(req);

        // 2. 向量检索商品
        List<VectorStoreGateway.VectorSearchResult> products = searchProducts(req.getMessage());

        // 3. 构建对话（系统提示词 + 检索结果 + 对话历史 + 用户消息）
        List<AiChatMessage> messages = buildMessages(req, products);

        // 4. LLM 流式
        return aiChatGateway.stream(AiChatRequest.of(messages))
                .map(chunk -> chunk.content() != null ? chunk.content() : "");
    }

    @Override
    public ShoppingGuideRes chat(ShoppingGuideReq req) {
        // 1. Embedding 用户意图 → 存入 user_think_posts
        saveUserIntent(req);

        // 2. 向量检索商品
        List<VectorStoreGateway.VectorSearchResult> products = searchProducts(req.getMessage());

        // 3. 构建对话
        List<AiChatMessage> messages = buildMessages(req, products);

        // 4. LLM 非流式
        String reply = aiChatGateway.complete(AiChatRequest.of(messages));

        // 5. 构建响应
        ShoppingGuideRes res = new ShoppingGuideRes();
        res.setReply(reply);
        res.setProducts(toRecommendedProducts(products));
        return res;
    }

    // ==================== Embedding 用户意图 → user_think_posts ====================

    /**
     * 把用户当前消息 Embedding 存入 user_think_posts（异步，不影响主流程）
     * <p>后续选品推荐时可从 user_think_posts 检索该用户的历史意图，实现个性化推荐。</p>
     */
    private void saveUserIntent(ShoppingGuideReq req) {
        try {
            UserThinkPostDocument doc = new UserThinkPostDocument(
                    req.getMessage(),
                    null,  // preferenceSummary（后续由定时任务聚合）
                    null,  // interestedCategories
                    null,  // interestedBrands
                    req.getAccountId(),
                    null,  // identity
                    null,  // client
                    1,     // searchCount
                    LocalDateTime.now(),
                    LocalDateTime.now()
            );
            vectorStoreGateway.add(
                    doc.collection(),
                    List.of(doc.toEmbeddingText()),
                    doc.toMetadata(),
                    List.of(doc.pointId())
            );
            log.info("用户意图已存入向量库 accountId={}", req.getAccountId());
        } catch (Exception e) {
            log.warn("用户意图 Embedding 失败（不影响主流程）: {}", e.getMessage());
        }
    }

    // ==================== 向量检索商品 → spu_posts ====================

    private List<VectorStoreGateway.VectorSearchResult> searchProducts(String query) {
        try {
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

        // 系统提示词（注入检索到的商品）
        StringBuilder systemPrompt = new StringBuilder("""
                你是供应链平台的购物导购助手，服务于普通会员消费者。
                你的能力：根据会员需求推荐合适的商品、解答商品规格/价格/售后问题、引导下单。
                
                约束：
                - 只推荐平台在售商品，不编造
                - 不泄露供应商/渠道商内部价格体系
                - 回复使用 markdown 格式，善用列表、加粗
                - 答不出时坦诚告知
                """);

        if (!products.isEmpty()) {
            systemPrompt.append("\n\n**当前可推荐的商品（从商品库检索）：**\n");
            for (int i = 0; i < products.size(); i++) {
                var r = products.get(i);
                String category = r.metadata().get("category") != null
                        ? r.metadata().get("category").toString() : "";
                systemPrompt.append(String.format("%d. [%.2f] %s | 分类：%s\n",
                        i + 1, r.score(), r.content(), category));
            }
            systemPrompt.append("\n优先推荐上述商品。如果用户需求与商品无关，用自然语言回答。\n");
        }

        messages.add(new AiChatMessage(AiChatRole.SYSTEM, systemPrompt.toString()));

        // 对话历史
        if (req.getHistory() != null) {
            for (ShoppingGuideReq.ChatMessage msg : req.getHistory()) {
                AiChatRole role = "user".equals(msg.getRole()) ? AiChatRole.USER : AiChatRole.ASSISTANT;
                messages.add(new AiChatMessage(role, msg.getContent()));
            }
        }

        // 当前用户消息
        messages.add(new AiChatMessage(AiChatRole.USER, req.getMessage()));

        return messages;
    }

    // ==================== 工具方法 ====================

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
