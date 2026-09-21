package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.document.UserThinkPostDocument;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 购物导购策略（会员消费者，轻量意图澄清 → 向量检索 → 商品卡片 + 导购话术）
 *
 * <p>核心流程：
 * ① 每轮先沉淀用户意图到 user_think_posts 向量库（失败静默，不影响主流程）
 * ② 第一轮非流式 LLM：注入会话历史 + 当轮消息，输出意图 JSON（action + slots + reply）
 * ③ action=ASK 完全无方向且未追问过 → 只问一句（最多追问 1 轮，靠历史重放判定）
 * ④ action=RECOMMEND（默认）→ 槽位拼检索文本 + 预算转分硬过滤 → 全平台在售商品向量检索
 * ⑤ 检索结果转商品卡片（products chunk）+ 第二轮 LLM 导购话术（markdown chunk）</p>
 *
 * <p>轻量化差异（对比选品助手）：无必要槽位（预算未提不过滤）、无总结确认环节、反馈即迭代重新推荐</p>
 * <p>容错口径：意图沉淀失败静默；JSON 解析失败/检索异常/空结果/话术生成失败均短路或降级</p>
 * <p>对外表达：AI 话术不复述商品明细（卡片由系统呈现），不出现相似度、字段名等内部信息</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShoppingGuideChatStrategy implements AiAgentChatStrategy {

    /** 检索条数 */
    private static final int TOP_K = 10;

    /** 价格单位换算（槽位元 → payload 分） */
    private static final long PRICE_UNIT = 100;

    /** 第一轮系统提示词（意图判定协议） */
    private static final String TURN_SYSTEM_PROMPT = """
            你是供应链平台的购物导购，服务于普通会员消费者，帮用户快速找到想要的商品。

            ## 输出协议
            根据对话历史与用户最新消息，只输出如下 JSON，不要包含其他文字：
            {"action":"ASK|RECOMMEND","slots":{"category":"商品品类","budgetMin":预算下限（元，数字或null）,"budgetMax":预算上限（元，数字或null）,"audience":"给谁用","scenario":"使用场景","style":"风格偏好"},"reply":"面向消费者的中文回复"}

            ## action 判定规则
            1. RECOMMEND（默认）：用户需求已能定位商品方向（有品类，或有明确人群/场景），或对话中你上一条回复已经是追问 → 直接推荐
            2. ASK：用户输入完全无方向（既无品类也无人群/场景，如"推荐点东西"），且你此前未追问过 → 只问一句最关键的（想买什么品类，或给谁用、预算多少，任选其一）

            ## 规则
            - slots 必须累积完整：保留历史已确认信息，按用户最新消息增量修改；用户嫌贵、换风格等反馈要更新对应槽位
            - 预算单位元；用户未提预算就不追问、不虚构
            - reply 为中文口语，亲切自然、简短，不出现字段名、JSON、英文标识与系统实现描述
            - 不编造商品、不承诺库存与价格，推荐由系统执行
            """;

    /** 第二轮系统提示词（导购推荐话术） */
    private static final String ADVICE_SYSTEM_PROMPT = """
            你是购物导购。系统已按用户需求检索出匹配商品，并以商品卡片展示给用户。
            请输出导购推荐话术：
            - 第一句话自然承接用户需求（如"给女朋友的礼物，这几款都很合适"）
            - 2-3 条整体挑选建议（结合需求与商品特点，如价位分布、风格差异、怎么选）
            - 末尾引导反馈（如"想看别的风格或调整预算，随时告诉我"）
            禁止：复述商品列表或输出表格（卡片已由系统展示）；编造列表之外的商品信息；出现相似度、匹配分等内部指标；使用 emoji
            """;

    /** 解析失败兜底话术 */
    private static final String FALLBACK_TURN = "抱歉没听清，想买点什么？说个品类或用途，我帮你挑";

    /** 检索异常话术 */
    private static final String SEARCH_FAIL = "商品暂时查不到，稍后再试试";

    /** 空结果话术 */
    private static final String EMPTY_RESULT = "没找到太合适的，换个说法或者调整下预算试试？";

    /** 第二轮话术失败/空白时的降级引导语 */
    private static final String FALLBACK_ADVICE = "这几款是为您挑的，想调整预算或风格随时告诉我";

    private final AiChatGateway chatGateway;
    private final AiChatMemory chatMemory;
    private final VectorStoreGateway vectorStoreGateway;

    /** 单轮意图判定结果（LLM JSON 输出解析产物，仅策略内部使用）
     *
     * @param action ASK 追问一句 / RECOMMEND 执行推荐
     * @param slots  累积后的完整意图槽位
     * @param reply  面向用户的回复文本
     */
    private record GuideTurn(String action, GuideSlots slots, String reply) {}

    /** 购物意图槽位（全可选，无必要项；预算未提则不做价格过滤）
     *
     * @param category  商品品类
     * @param budgetMin 预算下限（元）
     * @param budgetMax 预算上限（元）
     * @param audience  给谁用（人群）
     * @param scenario  使用场景
     * @param style     风格偏好
     */
    private record GuideSlots(String category, Long budgetMin, Long budgetMax,
                              String audience, String scenario, String style) {}

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SHOPPING_GUIDE;
    }

    /**
     * 轻量状态机对话（非流式判定，输出为商品卡片 chunk + 导购话术 markdown chunk 或单文本 chunk）
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> Flux.fromIterable(
                chat(req, chatMemory.history(req.sessionId()), req.sessionId())));
    }

    /**
     * 单轮对话：意图判定 → 按 action 分支（ASK 回文本，RECOMMEND 走推荐）
     */
    private List<AiChatChunk> chat(AiAgentChatReq req, List<AiChatMessage> history, String sessionId) {
        AiChatMessage userMessage = new AiChatMessage(AiChatRole.USER, req.message());

        // 意图沉淀（每轮执行，失败静默）
        saveUserIntent(req.accountId(), req.message());

        String response;
        try {
            response = chatGateway.complete(AiChatRequest.of(
                    buildTurnMessages(history, userMessage)));
        } catch (Exception e) {
            log.error("导购意图判定失败: sessionId={}", sessionId, e);
            return finish(sessionId, userMessage, "回答生成失败，请稍后再试");
        }

        GuideTurn turn = parseTurn(response);
        if (turn == null) {
            log.warn("导购意图判定解析失败: {}", response);
            return finish(sessionId, userMessage, FALLBACK_TURN);
        }

        return "RECOMMEND".equals(turn.action())
                ? doRecommend(sessionId, userMessage, turn)
                : finish(sessionId, userMessage, turn.reply());
    }

    /**
     * RECOMMEND 执行：向量检索 → 商品卡片 + 第二轮导购话术
     */
    private List<AiChatChunk> doRecommend(String sessionId, AiChatMessage user, GuideTurn turn) {
        GuideSlots slots = turn.slots();

        List<VectorStoreGateway.VectorSearchResult> results;
        try {
            results = vectorStoreGateway.search(AiCollectionEnum.SPU_POSTS.getCode(), buildSearchText(slots),
                    TOP_K, buildFilter(slots));
        } catch (Exception e) {
            log.warn("导购向量检索失败: {}", e.getMessage());
            return finish(sessionId, user, SEARCH_FAIL);
        }
        if (results.isEmpty()) {
            return finish(sessionId, user, EMPTY_RESULT);
        }

        // 第二轮：导购话术（失败/空白降级固定引导语，不影响卡片下发）
        String advice;
        try {
            advice = chatGateway.complete(AiChatRequest.of(buildAdviceMessages(turn, results)));
        } catch (Exception e) {
            log.warn("导购话术生成失败: {}", e.getMessage());
            advice = null;
        }
        if (advice == null || advice.isBlank()) {
            advice = FALLBACK_ADVICE;
        }

        // 记忆：assistant = 话术 + 已推荐摘要（供迭代轮 LLM 感知上轮结果）
        String memoryText = advice + "\n已推荐：" + results.stream()
                .map(this::titleOf).collect(Collectors.joining("、"));
        chatMemory.append(sessionId, List.of(user, new AiChatMessage(AiChatRole.ASSISTANT, memoryText)));

        // products 帧在前（卡片先行），话术 markdown 帧收尾
        return List.of(
                new AiChatChunk("", null, null, toProductCards(results)),
                new AiChatChunk(advice, "STOP")
        );
    }

    // ==================== 意图沉淀 ====================

    /**
     * 用户意图沉淀到 user_think_posts（每轮执行，失败静默不影响主流程）
     */
    private void saveUserIntent(Long accountId, String message) {
        try {
            UserThinkPostDocument doc = new UserThinkPostDocument(
                    message, null, null, null, accountId, null, null,
                    1, LocalDateTime.now(), LocalDateTime.now());
            vectorStoreGateway.add(doc.collection(), List.of(doc.toEmbeddingText()),
                    doc.toMetadata(), List.of(doc.pointId()));
        } catch (Exception e) {
            log.warn("用户意图沉淀失败（不影响主流程）: {}", e.getMessage());
        }
    }

    // ==================== 消息构建 ====================

    /**
     * 第一轮消息：意图判定提示词 + 会话历史 + 当轮用户消息
     */
    private List<AiChatMessage> buildTurnMessages(List<AiChatMessage> history, AiChatMessage user) {
        List<AiChatMessage> messages = new ArrayList<>();
        messages.add(new AiChatMessage(AiChatRole.SYSTEM, TURN_SYSTEM_PROMPT));
        messages.addAll(history);
        messages.add(user);
        return messages;
    }

    /**
     * 第二轮消息：导购话术提示词 + 需求描述与商品摘要
     */
    private List<AiChatMessage> buildAdviceMessages(GuideTurn turn,
                                                    List<VectorStoreGateway.VectorSearchResult> results) {
        StringBuilder sb = new StringBuilder();
        sb.append("用户需求：").append(describeSlots(turn.slots())).append("\n\n");
        sb.append("系统检索出的匹配商品：\n");
        for (int i = 0; i < results.size(); i++) {
            var r = results.get(i);
            sb.append(i + 1).append(". ").append(titleOf(r))
                    .append(" | ").append(str(r.metadata().get("categoryName")))
                    .append(" | ").append(str(r.metadata().get("brandName")))
                    .append(" | ").append(priceYuan(r.metadata().get("salePriceCent"))).append("元\n");
        }
        sb.append("\n请输出导购推荐话术");
        return List.of(
                new AiChatMessage(AiChatRole.SYSTEM, ADVICE_SYSTEM_PROMPT),
                new AiChatMessage(AiChatRole.USER, sb.toString())
        );
    }

    // ==================== 意图解析与查询构建 ====================

    /**
     * AI 输出 → 意图判定（提取 JSON 失败、解析异常或 action 非白名单返回 null）
     */
    private GuideTurn parseTurn(String response) {
        if (response == null || response.isBlank()) return null;
        String json = extractJson(response);
        if (json == null) return null;
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            String action = obj.getStr("action");
            if (!"ASK".equals(action) && !"RECOMMEND".equals(action)) {
                return null;
            }
            JSONObject s = obj.getJSONObject("slots");
            GuideSlots slots = new GuideSlots(
                    s != null ? s.getStr("category") : null,
                    s != null ? s.getLong("budgetMin") : null,
                    s != null ? s.getLong("budgetMax") : null,
                    s != null ? s.getStr("audience") : null,
                    s != null ? s.getStr("scenario") : null,
                    s != null ? s.getStr("style") : null
            );
            return new GuideTurn(action, slots, obj.getStr("reply"));
        } catch (Exception e) {
            log.warn("导购意图 JSON 解析失败: {}", json, e);
            return null;
        }
    }

    /**
     * 检索文本 = 品类 + 人群 + 场景 + 风格拼接（预算走硬过滤不进文本）
     */
    private String buildSearchText(GuideSlots s) {
        StringBuilder sb = new StringBuilder();
        if (s.category() != null) sb.append(s.category()).append(" ");
        if (s.audience() != null) sb.append(s.audience()).append(" ");
        if (s.scenario() != null) sb.append(s.scenario()).append(" ");
        if (s.style() != null) sb.append(s.style());
        return sb.toString().trim();
    }

    /**
     * 槽位 → 过滤条件（全平台在售无范围限制；预算提及才转分 range，未提返回空 Map 不过滤）
     */
    private Map<String, Object> buildFilter(GuideSlots s) {
        Map<String, Object> range = new LinkedHashMap<>();
        if (s.budgetMin() != null) range.put("$gte", s.budgetMin() * PRICE_UNIT);
        if (s.budgetMax() != null) range.put("$lte", s.budgetMax() * PRICE_UNIT);
        if (range.isEmpty()) return Map.of();
        return Map.of("salePriceCent", range);
    }

    // ==================== 结果映射 ====================

    /**
     * 检索结果 → 商品卡片（spuId/spuName/categoryName/brandName/salePriceCent）
     */
    private List<Map<String, Object>> toProductCards(List<VectorStoreGateway.VectorSearchResult> results) {
        return results.stream().map(r -> {
            Map<String, Object> m = r.metadata();
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("spuId", m.get("spuId"));
            card.put("spuName", titleOf(r));
            card.put("categoryName", m.get("categoryName"));
            card.put("brandName", m.get("brandName"));
            card.put("salePriceCent", m.get("salePriceCent"));
            return card;
        }).toList();
    }

    /**
     * 商品标题（payload 优先；存量索引重建前无 spuName，退化截断 embedding 文本占位）
     */
    private String titleOf(VectorStoreGateway.VectorSearchResult r) {
        Object name = r.metadata().get("spuName");
        if (name != null && !name.toString().isBlank()) return name.toString();
        return r.content() != null && r.content().length() > 40
                ? r.content().substring(0, 40) : String.valueOf(r.content());
    }

    /**
     * 槽位 → 中文需求描述（注入第二轮提示词）
     */
    private String describeSlots(GuideSlots s) {
        StringBuilder sb = new StringBuilder();
        if (s.category() != null) sb.append("品类 ").append(s.category());
        if (s.budgetMin() != null || s.budgetMax() != null) {
            sb.append("，预算 ");
            if (s.budgetMin() != null && s.budgetMax() != null) sb.append(s.budgetMin()).append("-").append(s.budgetMax()).append("元");
            else if (s.budgetMin() != null) sb.append(s.budgetMin()).append("元以上");
            else sb.append(s.budgetMax()).append("元以内");
        }
        if (s.audience() != null) sb.append("，人群 ").append(s.audience());
        if (s.scenario() != null) sb.append("，场景 ").append(s.scenario());
        if (s.style() != null) sb.append("，风格 ").append(s.style());
        return sb.toString();
    }

    // ==================== 通用工具 ====================

    /**
     * 单文本轮收口：成对写记忆 + 单 markdown chunk
     */
    private List<AiChatChunk> finish(String sessionId, AiChatMessage user, String reply) {
        chatMemory.append(sessionId, List.of(user, new AiChatMessage(AiChatRole.ASSISTANT, reply)));
        return List.of(new AiChatChunk(reply, "STOP"));
    }

    /**
     * 从 AI 回复中提取 JSON（优先 ```json 代码块，退化到裸大括号）
     */
    private String extractJson(String text) {
        int start = text.indexOf("```json");
        if (start >= 0) {
            start = text.indexOf("\n", start) + 1;
            int end = text.indexOf("```", start);
            if (end > start) return text.substring(start, end).trim();
        }
        start = text.indexOf("{");
        if (start >= 0) {
            int end = text.lastIndexOf("}");
            if (end > start) return text.substring(start, end + 1).trim();
        }
        return null;
    }

    /**
     * null 安全字符串（空值转占位横杠）
     */
    private String str(Object val) {
        return val != null ? String.valueOf(val) : "-";
    }

    /**
     * payload 分 → 元展示文本
     */
    private String priceYuan(Object cent) {
        if (cent instanceof Number n) {
            long yuan = n.longValue() / PRICE_UNIT;
            long fen = Math.abs(n.longValue() % PRICE_UNIT);
            return fen == 0 ? String.valueOf(yuan) : yuan + "." + String.format("%02d", fen);
        }
        return "-";
    }
}
