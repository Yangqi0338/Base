package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SelectionScopeApi;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PalletScopeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 选品助手策略（渠道商，槽位状态机：需求澄清 → 确认 → 向量检索）
 *
 * <p>核心流程：
 * ① 第一轮非流式 LLM：注入会话历史 + 当轮消息，输出槽位 JSON（action + slots + missing + reply）
 * ② action=ASK 缺必要槽位（品类/价格区间/人群或场景）→ 追问；action=SUMMARIZE 齐备 → 总结待确认
 * ③ action=SEARCH（用户确认或明确修正指令）→ 槽位拼检索文本 + 价格硬过滤（元转分）→ 向量检索 spu_posts
 * ④ 检索结果转商品卡片（products chunk，前端卡片渲染）+ 第二轮 LLM 输出整体推荐建议（markdown chunk）</p>
 *
 * <p>无状态设计：槽位不落存储，每轮由 LLM 从完整历史重放推断，重启换实例不丢上下文</p>
 * <p>范围硬约束：检索前实时查渠道商选品范围（与选品列表页同口径），绑定市场渠道商用
 * 可选商品 ID 并集作向量检索前置过滤，绝无范围外推荐</p>
 * <p>容错口径：JSON 解析失败/范围查询失败/空范围/检索异常/空结果均短路返回对应话术，不进第二轮 AI</p>
 * <p>对外表达：AI 文本不复述商品明细（卡片由系统呈现），不出现相似度、字段名等内部信息</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SelectionChatStrategy implements AiAgentChatStrategy {

    /** 检索条数 */
    private static final int TOP_K = 10;

    /** 价格单位换算（槽位元 → payload 分） */
    private static final long PRICE_UNIT = 100;

    /** 第一轮系统提示词（槽位状态机协议） */
    private static final String TURN_SYSTEM_PROMPT = """
            你是供应链平台的选品助手，服务于渠道商，帮助渠道商用最少的对话确认选品需求，再从商品库检索匹配商品。

            ## 输出协议
            根据对话历史（含已收集的需求信息）与用户最新消息，只输出如下 JSON，不要包含其他文字：
            {"action":"ASK|SUMMARIZE|SEARCH","slots":{"category":"商品品类","priceMin":价格下限（元，数字或null）,"priceMax":价格上限（元，数字或null）,"audience":"目标人群","scenario":"使用场景","style":"风格偏好"},"missing":["缺失的必要信息名"],"reply":"面向渠道商的中文回复"}

            ## action 判定规则
            1. ASK：必要信息（品类、价格区间、人群或场景）仍有缺失。reply 自然追问缺失项，一次最多问 2 项，不重复问对话中已明确的信息
            2. SUMMARIZE：必要信息齐备且用户尚未确认本次需求。reply 完整复述需求（品类/价位/人群/场景/风格），末尾询问"为你检索匹配商品？"
            3. SEARCH：用户对需求总结明确确认（如"确认/对/是的/开始吧"），或对已有检索结果给出明确修正指令（如"价格降到50以下""换成户外场景"）。按修正更新 slots 后输出
               - 修正指令模糊（如"再便宜点"未给具体价位、"换个风格"未指明方向）→ 输出 SUMMARIZE，复述修正后需求再确认

            ## 规则
            - slots 必须累积完整：保留历史已确认的全部信息，只按用户最新消息增量修改
            - 价格统一为元；用户说"百元以内"即 priceMax=100、priceMin=null
            - missing 只填必要信息缺失项：category / priceRange / audienceOrScenario
            - reply 为中文口语，不出现字段名、JSON、英文标识与系统实现描述
            - 不编造商品、不承诺库存与价格，检索由系统执行
            """;

    /** 第二轮系统提示词（整体推荐建议） */
    private static final String ADVICE_SYSTEM_PROMPT = """
            你是选品助手。系统已按用户需求检索出匹配商品，并将以商品卡片展示给用户。
            请基于用户需求与商品列表输出整体选品建议：
            - 第一句话概括匹配情况
            - 2-3 条针对性建议（结合需求与商品特点，如价位分布、风格差异、搭配方向）
            - 末尾引导用户反馈（如"想调整价位或风格，直接告诉我"）
            禁止：复述商品列表或输出表格（卡片已由系统展示）；编造列表之外的商品信息；出现相似度、匹配分等内部指标；使用 emoji
            """;

    /** 第二轮建议失败/空白时的降级引导语 */
    private static final String FALLBACK_ADVICE = "以上是为您匹配的商品，想调整价位、品类或风格，直接告诉我";

    /** 绑定市场但无可选商品时的短路话术 */
    private static final String EMPTY_SCOPE_REPLY = "当前没有可选商品，请先在选品中心绑定市场，或联系运营开通全平台选品";

    private final AiChatGateway chatGateway;
    private final AiChatMemory chatMemory;
    private final VectorStoreGateway vectorStoreGateway;
    private final SelectionScopeApi selectionScopeApi;

    /** 单轮槽位判定结果（LLM JSON 输出解析产物，仅策略内部使用）
     *
     * @param action  ASK 追问 / SUMMARIZE 待确认 / SEARCH 执行检索
     * @param slots   累积后的完整需求槽位
     * @param missing 缺失的必要信息名
     * @param reply   面向用户的回复文本
     */
    private record SelectionTurn(String action, SelectionSlots slots, List<String> missing, String reply) {}

    /** 选品需求槽位（必要：品类/价格区间/人群或场景，其余可选）
     *
     * @param category 商品品类
     * @param priceMin 价格下限（元）
     * @param priceMax 价格上限（元）
     * @param audience 目标人群
     * @param scenario 使用场景
     * @param style    风格偏好
     */
    private record SelectionSlots(String category, Long priceMin, Long priceMax,
                                   String audience, String scenario, String style) {}

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SELECTION;
    }

    /**
     * 状态机对话（非流式判定，输出为商品卡片 chunk + 建议 markdown chunk 或单文本 chunk）
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> Flux.fromIterable(
                chat(req, chatMemory.history(req.sessionId()), req.sessionId())));
    }

    /**
     * 单轮对话：槽位判定 → 按 action 分支（ASK/SUMMARIZE 回文本，SEARCH 走检索）
     */
    private List<AiChatChunk> chat(AiAgentChatReq req, List<AiChatMessage> history, String sessionId) {
        AiChatMessage userMessage = new AiChatMessage(AiChatRole.USER, req.message());

        String response;
        try {
            response = chatGateway.complete(AiChatRequest.of(
                    buildTurnMessages(history, userMessage)));
        } catch (Exception e) {
            log.error("选品槽位判定失败: sessionId={}", sessionId, e);
            return finish(sessionId, userMessage, "回答生成失败，请稍后再试");
        }

        SelectionTurn turn = parseTurn(response);
        if (turn == null) {
            log.warn("选品槽位判定解析失败: {}", response);
            return finish(sessionId, userMessage, "抱歉，刚才没跟上，方便再说一次选品需求吗？");
        }

        return switch (turn.action()) {
            case "ASK", "SUMMARIZE" -> finish(sessionId, userMessage, turn.reply());
            case "SEARCH" -> doSearch(sessionId, req.accountId(), userMessage, turn);
            // action 非白名单已被 parseTurn 拦截，此分支仅为穷举兜底
            default -> finish(sessionId, userMessage, "好的，我们先明确一下需求：" + turn.reply());
        };
    }

    /**
     * SEARCH 执行：范围硬过滤 + 向量检索 → 商品卡片 + 第二轮推荐建议
     */
    private List<AiChatChunk> doSearch(String sessionId, Long accountId, AiChatMessage user, SelectionTurn turn) {
        SelectionSlots slots = turn.slots();

        // 范围硬约束：与选品列表页同口径实时查（全平台不限制，绑定市场用可选商品并集前置过滤）
        SelectionScope scope;
        try {
            scope = selectionScopeApi.querySelectionScope(accountId);
        } catch (Exception e) {
            log.warn("选品范围查询失败: {}", e.getMessage());
            return finish(sessionId, user, "选品范围暂时查不到，请稍后再试");
        }
        if (scope.scope() == PalletScopeEnum.Scope.BIND_MARKET && scope.spuIds().isEmpty()) {
            return finish(sessionId, user, EMPTY_SCOPE_REPLY);
        }

        List<VectorStoreGateway.VectorSearchResult> results;
        try {
            results = vectorStoreGateway.search(AiCollectionEnum.SPU_POSTS.getCode(), buildSearchText(slots),
                    TOP_K, buildFilter(slots, scope));
        } catch (Exception e) {
            log.warn("选品向量检索失败: {}", e.getMessage());
            return finish(sessionId, user, "商品检索暂时不太顺畅，请稍后再试");
        }
        if (results.isEmpty()) {
            return finish(sessionId, user, "这个价位区间暂时没有匹配的商品，要不要调整一下价位或品类？");
        }

        // 第二轮：整体推荐建议（失败/空白降级固定引导语，不影响卡片下发）
        String advice;
        try {
            advice = chatGateway.complete(AiChatRequest.of(buildAdviceMessages(turn, results)));
        } catch (Exception e) {
            log.warn("选品推荐建议生成失败: {}", e.getMessage());
            advice = null;
        }
        if (advice == null || advice.isBlank()) {
            advice = FALLBACK_ADVICE;
        }

        // 记忆：assistant = 建议 + 已推荐摘要（供迭代轮 LLM 感知上轮结果）
        String memoryText = advice + "\n已推荐：" + results.stream()
                .map(this::titleOf).collect(Collectors.joining("、"));
        chatMemory.append(sessionId, List.of(user, new AiChatMessage(AiChatRole.ASSISTANT, memoryText)));

        // products 帧在前（卡片先行），建议 markdown 帧收尾
        return List.of(
                new AiChatChunk("", null, null, toProductCards(results)),
                new AiChatChunk(advice, "STOP")
        );
    }

    // ==================== 消息构建 ====================

    /**
     * 第一轮消息：槽位状态机提示词 + 会话历史 + 当轮用户消息
     */
    private List<AiChatMessage> buildTurnMessages(List<AiChatMessage> history, AiChatMessage user) {
        List<AiChatMessage> messages = new ArrayList<>();
        messages.add(new AiChatMessage(AiChatRole.SYSTEM, TURN_SYSTEM_PROMPT));
        messages.addAll(history);
        messages.add(user);
        return messages;
    }

    /**
     * 第二轮消息：建议提示词 + 需求总结与商品摘要
     */
    private List<AiChatMessage> buildAdviceMessages(SelectionTurn turn,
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
        sb.append("\n请输出整体选品建议");
        return List.of(
                new AiChatMessage(AiChatRole.SYSTEM, ADVICE_SYSTEM_PROMPT),
                new AiChatMessage(AiChatRole.USER, sb.toString())
        );
    }

    // ==================== 槽位解析与查询构建 ====================

    /**
     * AI 输出 → 槽位判定（提取 JSON 失败、解析异常或 action 非白名单返回 null）
     */
    private SelectionTurn parseTurn(String response) {
        if (response == null || response.isBlank()) return null;
        String json = extractJson(response);
        if (json == null) return null;
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            String action = obj.getStr("action");
            if (!"ASK".equals(action) && !"SUMMARIZE".equals(action) && !"SEARCH".equals(action)) {
                return null;
            }
            JSONObject s = obj.getJSONObject("slots");
            SelectionSlots slots = new SelectionSlots(
                    s != null ? s.getStr("category") : null,
                    s != null ? s.getLong("priceMin") : null,
                    s != null ? s.getLong("priceMax") : null,
                    s != null ? s.getStr("audience") : null,
                    s != null ? s.getStr("scenario") : null,
                    s != null ? s.getStr("style") : null
            );
            return new SelectionTurn(action, slots, strList(obj.getJSONArray("missing")), obj.getStr("reply"));
        } catch (Exception e) {
            log.warn("选品槽位 JSON 解析失败: {}", json, e);
            return null;
        }
    }

    /**
     * 检索文本 = 品类 + 人群 + 场景 + 风格拼接（价格走硬过滤不进文本）
     */
    private String buildSearchText(SelectionSlots s) {
        StringBuilder sb = new StringBuilder();
        if (s.category() != null) sb.append(s.category()).append(" ");
        if (s.audience() != null) sb.append(s.audience()).append(" ");
        if (s.scenario() != null) sb.append(s.scenario()).append(" ");
        if (s.style() != null) sb.append(s.style());
        return sb.toString().trim();
    }

    /**
     * 槽位 + 范围 → 过滤条件（绑定市场附 spuId in，价格转分 range，多 key AND；都空返回空 Map 不过滤）
     */
    private Map<String, Object> buildFilter(SelectionSlots s, SelectionScope scope) {
        Map<String, Object> filter = new LinkedHashMap<>();
        if (scope.scope() == PalletScopeEnum.Scope.BIND_MARKET) {
            filter.put("spuId", scope.spuIds());
        }
        Map<String, Object> range = new LinkedHashMap<>();
        if (s.priceMin() != null) range.put("$gte", s.priceMin() * PRICE_UNIT);
        if (s.priceMax() != null) range.put("$lte", s.priceMax() * PRICE_UNIT);
        if (!range.isEmpty()) {
            filter.put("salePriceCent", range);
        }
        return filter;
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
    private String describeSlots(SelectionSlots s) {
        StringBuilder sb = new StringBuilder();
        if (s.category() != null) sb.append("品类 ").append(s.category());
        if (s.priceMin() != null || s.priceMax() != null) {
            sb.append("，价位 ");
            if (s.priceMin() != null && s.priceMax() != null) sb.append(s.priceMin()).append("-").append(s.priceMax()).append("元");
            else if (s.priceMin() != null) sb.append(s.priceMin()).append("元以上");
            else sb.append(s.priceMax()).append("元以内");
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
     * JSON 数组 → 字符串列表
     */
    private List<String> strList(JSONArray arr) {
        if (arr == null || arr.isEmpty()) return List.of();
        return arr.toList(String.class);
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
