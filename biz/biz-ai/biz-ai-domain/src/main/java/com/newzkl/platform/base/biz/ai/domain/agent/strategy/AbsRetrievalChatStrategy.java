package com.newzkl.platform.base.biz.ai.domain.agent.strategy;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatStrategy;
import com.newzkl.platform.base.biz.ai.domain.agent.support.DemandSlots;
import com.newzkl.platform.base.biz.ai.domain.agent.support.DemandSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.support.DisplayProduct;
import com.newzkl.platform.base.biz.ai.domain.agent.support.LlmJsonSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.support.PriceView;
import com.newzkl.platform.base.biz.ai.domain.agent.support.ProductCardSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.support.RetrievalSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.support.TurnResult;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.ai.model.AiTokenUsage;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 检索类 Agent 对话模板（需求判定 → 检索 → 商品卡片 + 整体话术）
 *
 * <p>固定流程：
 * ① 每轮先执行前置动作（可空），再取会话历史与当轮消息做一轮判定，输出需求槽位与动作
 * ② 动作为追问或待确认 → 直接回文本，本轮结束
 * ③ 动作为检索 → 向量库按槽位召回候选商品 → 带账户与召回商品集合回查业务库筛选 → 展开展示单元 → 生成整体话术
 * ④ 检索轮先下发商品卡片，再增量生成话术，正常完成后成对写入会话记忆</p>
 *
 * <p>差异全部通过钩子表达：提示词、动作集合、槽位键名、范围与过滤条件、前置动作、容错话术；
 * 新增同类 Agent 只需新增子类与提示词常量</p>
 *
 * <p>容错口径：前置动作失败静默；判定解析失败、范围回筛失败、检索异常、空结果、话术生成为空
 * 均短路或降级，话术已部分下发后失败则上报异常，不写入半轮记忆</p>
 *
 * @author KC
 */
@Slf4j
public abstract class AbsRetrievalChatStrategy implements AiAgentChatStrategy {

    /**
     * 检索条数
     */
    protected static final int TOP_K = 10;

    /**
     * 候选过采样倍数（召回混入主图点且业务筛选会再损耗，过采样保证文本点凑满条数）
     */
    private static final int CANDIDATE_FACTOR = 2;

    /**
     * 判定失败统一话术（各 Agent 共用）
     */
    protected static final String TURN_FAIL_REPLY = "回答生成失败，请稍后再试";

    /**
     * 追问动作名（价格解析失败时回到追问）
     */
    protected static final String ACTION_ASK = "ASK";

    /**
     * 价格缺失项名（回到追问时提示缺失价格区间）
     */
    private static final String PRICE_MISSING_NAME = "priceRange";

    protected final AiChatGateway chatGateway;
    protected final AiChatMemory chatMemory;
    protected final VectorStoreGateway vectorStoreGateway;

    protected AbsRetrievalChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory,
                                       VectorStoreGateway vectorStoreGateway) {
        this.chatGateway = chatGateway;
        this.chatMemory = chatMemory;
        this.vectorStoreGateway = vectorStoreGateway;
    }

    // ==================== 子类差异（钩子）====================

    /**
     * 日志标识（如 选品 / 导购）
     */
    protected abstract String logTag();

    /**
     * 一轮判定系统提示词
     */
    protected abstract String turnPrompt();

    /**
     * 二轮整体话术系统提示词
     */
    protected abstract String advicePrompt();

    /**
     * 二轮提示词末尾指令（如 请输出整体选品建议）
     */
    protected abstract String adviceInstruction();

    /**
     * 触发检索的动作名
     */
    protected abstract String searchAction();

    /**
     * 合法动作白名单（不在白名单的判定视为解析失败）
     */
    protected abstract Set<String> allowedActions();

    /**
     * 判定 JSON 的槽位字段 → 需求槽位
     *
     * <p>返回 null 表示模型给出的价格无法解析为数值，模板会改为追问价位而非静默丢弃价格
     */
    protected abstract DemandSlots toSlots(JSONObject slots);

    /**
     * 需求描述中的价格文案（如 价位 / 预算）
     */
    protected abstract String priceLabel();

    /**
     * 价格口径（决定价格过滤字段与卡片价格标签，不同身份可见价格不同）
     */
    protected abstract PriceView priceView();

    /**
     * 判定解析失败话术
     */
    protected abstract String parseFailReply();

    /**
     * 价格无法解析为数值时的追问话术（默认沿用判定失败话术）
     */
    protected String priceParseFailReply() {
        return parseFailReply();
    }

    /**
     * 检索异常话术
     */
    protected abstract String searchFailReply();

    /**
     * 检索空结果话术
     */
    protected abstract String emptyResultReply();

    /**
     * 二轮话术失败或空白时的降级引导语
     */
    protected abstract String fallbackAdvice();

    /**
     * 每轮进入判定前的动作（默认无，可做意图沉淀等副作用）
     */
    protected void beforeTurn(AiAgentChatReq req) {
    }

    /**
     * 回筛范围（默认无范围限制，返回 null 表示不限制；入参为召回命中的商品 ID，只回查这批商品的归属）
     */
    protected SelectionScope resolveScope(Long accountId, List<Long> recalledSpuIds) {
        return null;
    }

    /**
     * 范围回筛失败话术（默认与空结果话术同，失败时不降级为不过滤，避免越权放量）
     */
    protected String scopeFailReply() {
        return emptyResultReply();
    }

    /**
     * 绑定市场下召回结果被筛空时的话术（默认与空结果话术同）
     */
    protected String emptyScopeReply() {
        return emptyResultReply();
    }

    /**
     * 检索前动作（默认无）
     */
    protected void beforeRetrieve(AiAgentChatReq req, DemandSlots slots) {
    }

    /**
     * 检索所在集合（默认商品集合，可切换版本或分库）
     */
    protected String collection() {
        return AiCollectionEnum.SPU_POSTS.getCode();
    }

    /**
     * 槽位 → 向量检索过滤条件（默认仅价格区间相交，全空返回空 Map 不过滤）
     *
     * <p>可见性与归属类条件不在向量侧过滤，故不接收范围，改由 {@link #postRecallFilter} 处理
     */
    protected Map<String, Object> buildFilter(DemandSlots slots) {
        return ProductCardSupport.priceRangeFilter(priceView(), slots.getPriceMin(), slots.getPriceMax());
    }

    /**
     * 召回结果 → 召回结果（默认可视作不过滤）
     *
     * <p>可见性与归属类条件不在向量侧过滤，改在召回后按业务数据判定</p>
     *
     * @param hits  召回结果（仅文本点）
     * @param slots 需求槽位
     * @param scope 检索范围
     * @return 过滤后的召回结果
     */
    protected List<VectorStoreGateway.VectorSearchResult> postRecallFilter(
            List<VectorStoreGateway.VectorSearchResult> hits, DemandSlots slots, SelectionScope scope) {
        return hits;
    }

    /**
     * 检索命中 → 对外展示单元（默认一个命中一条，子类可展开为同一商品的多个在售来源）
     */
    protected List<DisplayProduct> expand(List<VectorStoreGateway.VectorSearchResult> hits, DemandSlots slots) {
        return ProductCardSupport.toDisplayProducts(hits, priceView());
    }

    /**
     * 候选过采样倍数（价格过滤在展示单元阶段执行的子类需要放大候选）
     */
    protected int candidateFactor() {
        return CANDIDATE_FACTOR;
    }

    /**
     * 单轮下发卡片上限
     */
    protected int cardLimit() {
        return TOP_K;
    }

    // ==================== 模板流程 ====================

    /**
     * 按用户需求生成推荐回答
     *
     * <p>首轮判定完整解析，检索成功后先发卡片，第二轮话术按模型生成增量下发</p>
     */
    @Override
    public Flux<AiChatChunk> chatStream(AiAgentChatReq req) {
        return Flux.defer(() -> chat(req, chatMemory.history(req.getSessionId())));
    }

    /**
     * 单轮对话：前置动作 → 判定 → 按动作分支（追问回文本，检索走检索）
     *
     * <p>判定与话术的用量分别带出，第二轮失败或取消也保留首轮已知消耗</p>
     */
    private Flux<AiChatChunk> chat(AiAgentChatReq req, List<AiChatMessage> history) {
        String sessionId = req.getSessionId();
        AiChatMessage userMessage = new AiChatMessage(AiChatRole.USER, req.getMessage());
        beforeTurn(req);

        List<AiChatMessage> messages = new ArrayList<>();
        messages.add(new AiChatMessage(AiChatRole.SYSTEM, turnPrompt()));
        messages.addAll(history);
        messages.add(userMessage);
        AiChatChunk turnChunk;
        try {
            turnChunk = chatGateway.complete(AiChatRequest.of(messages));
        } catch (Exception e) {
            log.error("{}判定失败: sessionId={}", logTag(), sessionId, e);
            return finish(sessionId, userMessage, TURN_FAIL_REPLY, null);
        }

        TurnResult turn = parseTurn(turnChunk.content());
        if (turn == null) {
            log.warn("{}判定解析失败: {}", logTag(), turnChunk.content());
            return finish(sessionId, userMessage, parseFailReply(), turnChunk.usage());
        }

        if (!searchAction().equals(turn.getAction())) {
            return finish(sessionId, userMessage, turn.getReply(), turnChunk.usage());
        }
        return Flux.just(new AiChatChunk("", null, turnChunk.usage()))
                .concatWith(Flux.defer(() -> doRetrieve(req, userMessage, turn)));
    }

    /**
     * 为用户检索并推荐可见商品
     */
    private Flux<AiChatChunk> doRetrieve(AiAgentChatReq req, AiChatMessage user, TurnResult turn) {
        String sessionId = req.getSessionId();
        DemandSlots slots = turn.getSlots();
        beforeRetrieve(req, slots);

        // ① 先向量召回（向量库只承载在架商品，可见性与归属类条件不在向量侧过滤）
        List<VectorStoreGateway.VectorSearchResult> results;
        try {
            results = vectorStoreGateway.search(collection(),
                    DemandSupport.retrievalText(slots), TOP_K * candidateFactor(), buildFilter(slots));
        } catch (Exception e) {
            log.warn("{}检索失败: {}", logTag(), e.getMessage());
            return finish(sessionId, user, searchFailReply(), null);
        }
        if (results.isEmpty()) {
            return finish(sessionId, user, emptyResultReply(), null);
        }
        // 只取文本点参与对话召回（主图点仅供外观检索场景），文本点每商品唯一，按分数降序；
        // 全部候选保留给召回后的业务筛选，最终条数由卡片上限收口
        List<VectorStoreGateway.VectorSearchResult> hits = results.stream()
                .filter(result -> !SpuPostDocument.isImagePointId(result.id()))
                .sorted(Comparator.comparingDouble(VectorStoreGateway.VectorSearchResult::score).reversed())
                .toList();
        if (hits.isEmpty()) {
            return finish(sessionId, user, emptyResultReply(), null);
        }

        // ② 再回查业务库筛选：带账户与召回的 spu 集合做定向回筛（选品为绑定市场）
        List<Long> recalledSpuIds = hits.stream()
                .map(RetrievalSupport::spuIdOf)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        SelectionScope scope;
        try {
            scope = resolveScope(req.getAccountId(), recalledSpuIds);
        } catch (Exception e) {
            log.warn("{}范围回筛失败: {}", logTag(), e.getMessage());
            return finish(sessionId, user, scopeFailReply(), null);
        }
        try {
            hits = postRecallFilter(hits, slots, scope);
        } catch (Exception e) {
            log.warn("{}召回后筛选失败: {}", logTag(), e.getMessage());
            return finish(sessionId, user, searchFailReply(), null);
        }
        // 召回命中但全被业务条件筛掉：绑定市场给范围引导，其余按通用空结果收口
        if (hits.isEmpty()) {
            boolean bindMarket = scope != null && scope.getPalletScope() == ChannelEnum.PalletScope.BIND_MARKET;
            return finish(sessionId, user, bindMarket ? emptyScopeReply() : emptyResultReply(), null);
        }

        // ③ 展开展示单元
        List<DisplayProduct> items;
        try {
            items = expand(hits, slots);
        } catch (Exception e) {
            log.warn("{}展示单元展开失败: {}", logTag(), e.getMessage());
            return finish(sessionId, user, searchFailReply(), null);
        }
        // 命中但展开阶段被过滤光（如价格全部超预算）同样按空结果收口
        if (items.isEmpty()) {
            return finish(sessionId, user, emptyResultReply(), null);
        }
        List<DisplayProduct> displayed = items.size() > cardLimit() ? items.subList(0, cardLimit()) : items;
        return Flux.just(new AiChatChunk("", null, null, displayed.stream().map(DisplayProduct::getCard).toList()))
                .concatWith(Flux.defer(() -> streamAdvice(sessionId, user, turn, displayed)));
    }

    private Flux<AiChatChunk> streamAdvice(String sessionId, AiChatMessage user,
                                          TurnResult turn, List<DisplayProduct> items) {
        StringBuilder answer = new StringBuilder();
        return Flux.defer(() -> chatGateway.stream(AiChatRequest.of(buildAdviceMessages(turn, items))))
                .map(chunk -> new AiChatChunk(chunk.content(), null, chunk.usage()))
                .doOnNext(chunk -> {
                    if (chunk.content() != null) {
                        answer.append(chunk.content());
                    }
                })
                .onErrorResume(error -> {
                    log.warn("{}整体话术生成失败: {}", logTag(), error.getMessage());
                    return answer.toString().isBlank() ? Flux.empty() : Flux.error(error);
                })
                .concatWith(Flux.defer(() -> {
                    String ending = answer.toString().isBlank() ? fallbackAdvice() : "";
                    answer.append(ending);
                    return Flux.just(new AiChatChunk(ending, "STOP"));
                }))
                .doOnComplete(() -> chatMemory.append(sessionId, List.of(user,
                        new AiChatMessage(AiChatRole.ASSISTANT,
                                answer + ProductCardSupport.recommendedSummaryOf(items)))));
    }

    // ==================== 消息构建与解析 ====================

    /**
     * 二轮消息：整体话术提示词 + 需求描述与展示商品摘要
     */
    private List<AiChatMessage> buildAdviceMessages(TurnResult turn, List<DisplayProduct> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("用户需求：").append(DemandSupport.describe(turn.getSlots(), priceLabel())).append("\n\n");
        sb.append("系统检索出的匹配商品：\n");
        for (int i = 0; i < items.size(); i++) {
            DisplayProduct item = items.get(i);
            sb.append(i + 1).append(". ").append(item.getTitle())
                    .append(" | ").append(item.getCategoryName())
                    .append(" | ").append(item.getBrandName())
                    .append(" | ").append(item.getPriceText()).append("元\n");
        }
        sb.append("\n").append(adviceInstruction());
        return List.of(
                new AiChatMessage(AiChatRole.SYSTEM, advicePrompt()),
                new AiChatMessage(AiChatRole.USER, sb.toString())
        );
    }

    /**
     * AI 输出 → 单轮判定（提取或解析失败、动作不在白名单、槽位解析异常均返回 null）
     */
    private TurnResult parseTurn(String response) {
        JSONObject obj = LlmJsonSupport.parseObj(response);
        if (obj == null) {
            return null;
        }
        String action = obj.getStr("action");
        if (!allowedActions().contains(action)) {
            return null;
        }
        try {
            DemandSlots slots = toSlots(obj.getJSONObject("slots"));
            if (slots == null) {
                // 模型给出了价格却解析不出数值：不静默丢弃价格，改为回到追问
                log.warn("{}价格解析失败，改为追问价位: {}", logTag(), response);
                return new TurnResult(ACTION_ASK, null, List.of(PRICE_MISSING_NAME), priceParseFailReply());
            }
            return new TurnResult(action, normalizeSlots(slots),
                    LlmJsonSupport.strList(obj.getJSONArray("missing")), obj.getStr("reply"));
        } catch (Exception e) {
            log.warn("{}槽位解析失败: {}", logTag(), response, e);
            return null;
        }
    }

    /**
     * 槽位归一（价格区间上下限颠倒时交换，避免生成永不相交的过滤条件）
     *
     * @param slots 原始槽位
     * @return 归一后的槽位
     */
    private DemandSlots normalizeSlots(DemandSlots slots) {
        Long priceMin = slots.getPriceMin();
        Long priceMax = slots.getPriceMax();
        if (priceMin != null && priceMax != null && priceMin > priceMax) {
            log.warn("{}价格区间上下限颠倒，已交换: min={}, max={}", logTag(), priceMin, priceMax);
            return new DemandSlots(slots.getCategory(), priceMax, priceMin,
                    slots.getAudience(), slots.getScenario(), slots.getStyle());
        }
        return slots;
    }

    // ==================== 通用工具 ====================

    /**
     * 单文本轮收口：成对写记忆 + 单 markdown 帧
     *
     * @param sessionId 会话 ID
     * @param user      当轮用户消息
     * @param reply     下发文本
     * @param usage     本轮已消耗的 token 用量，无则为空
     * @return 单帧增量
     */
    protected Flux<AiChatChunk> finish(String sessionId, AiChatMessage user, String reply, AiTokenUsage usage) {
        return Flux.just(new AiChatChunk(reply, "STOP", usage))
                .doOnComplete(() -> chatMemory.append(sessionId,
                        List.of(user, new AiChatMessage(AiChatRole.ASSISTANT, reply))));
    }
}
