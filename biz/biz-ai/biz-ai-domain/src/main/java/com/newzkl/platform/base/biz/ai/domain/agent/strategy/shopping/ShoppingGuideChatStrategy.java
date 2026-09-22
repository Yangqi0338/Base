package com.newzkl.platform.base.biz.ai.domain.agent.strategy.shopping;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.ChannelGoodsApi;
import com.newzkl.platform.base.biz.ai.domain.agent.support.DemandSlots;
import com.newzkl.platform.base.biz.ai.domain.agent.support.DisplayProduct;
import com.newzkl.platform.base.biz.ai.domain.agent.support.LlmJsonSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.support.PriceView;
import com.newzkl.platform.base.biz.ai.domain.agent.support.ProductCardSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.strategy.AbsRetrievalChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.document.UserThinkPostDocument;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.goods.ChannelGoodsRecord;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 购物导购策略（会员消费者，轻量意图澄清 → 检索 → 商品卡片 + 导购话术）
 *
 * <p>轻量化口径（对比选品助手）：无必要槽位，未提预算不做价格过滤，无总结确认环节，反馈即迭代重新推荐，
 * 且完全无方向时最多追问一轮（靠对话历史重放判定）</p>
 * <p>C 端可见口径：仅检索存在渠道商已上架且商品未下架的商品，可见开关由向量元数据承载</p>
 * <p>展示口径：命中商品后按渠道商铺货记录展开，同一商品最多 2 个在售来源，价格取各记录的渠道商售价，
 * 预算过滤作用于记录价，供货价不得下发</p>
 * <p>每轮先把用户原话沉淀为意图数据，沉淀失败不影响主流程</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class ShoppingGuideChatStrategy extends AbsRetrievalChatStrategy {

    /** 触发推荐的动作名
     */
    private static final String ACTION_RECOMMEND = "RECOMMEND";

    /** 合法动作白名单
     */
    private static final Set<String> ALLOWED_ACTIONS = Set.of("ASK", ACTION_RECOMMEND);

    /** 意图数据初始权重
     */
    private static final int INTENT_WEIGHT = 1;

    /** 候选过采样倍数（价格过滤在展开后执行，需要更大候选量）
     */
    private static final int CANDIDATE_FACTOR = 3;

    /** 单个商品最多展开的在售来源数
     */
    private static final int MAX_SOURCE_PER_SPU = 2;

    /** 单轮展开查询的条数上限（防止大批量返回）
     */
    private static final int RECORD_QUERY_LIMIT = 200;

    /** 元到分的换算系数
     */
    private static final long CENT_PER_YUAN = 100L;

    private final ChannelGoodsApi channelGoodsApi;

    public ShoppingGuideChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory,
                                     VectorStoreGateway vectorStoreGateway, ChannelGoodsApi channelGoodsApi) {
        super(chatGateway, chatMemory, vectorStoreGateway);
        this.channelGoodsApi = channelGoodsApi;
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SHOPPING_GUIDE;
    }

    @Override
    protected String logTag() {
        return "导购";
    }

    @Override
    protected String turnPrompt() {
        return ShoppingGuidePrompts.TURN_SYSTEM_PROMPT;
    }

    @Override
    protected String advicePrompt() {
        return ShoppingGuidePrompts.ADVICE_SYSTEM_PROMPT;
    }

    @Override
    protected String adviceInstruction() {
        return ShoppingGuidePrompts.ADVICE_INSTRUCTION;
    }

    @Override
    protected String priceLabel() {
        return ShoppingGuidePrompts.PRICE_LABEL;
    }

    /**
     * 价格口径：消费者看商品自身销售价（卡片价格由展开后的铺货记录覆盖）
     */
    @Override
    protected PriceView priceView() {
        return PriceView.sale();
    }

    @Override
    protected String searchAction() {
        return ACTION_RECOMMEND;
    }

    @Override
    protected Set<String> allowedActions() {
        return ALLOWED_ACTIONS;
    }

    @Override
    protected DemandSlots toSlots(JSONObject slots) {
        if (slots == null) {
            return new DemandSlots(null, null, null, null, null, null);
        }
        return new DemandSlots(slots.getStr("category"), slots.getLong("budgetMin"), slots.getLong("budgetMax"),
                slots.getStr("audience"), slots.getStr("scenario"), slots.getStr("style"));
    }

    /**
     * 槽位 → 过滤条件（仅 C 端可见，价格改为展开后按记录售价过滤）
     */
    @Override
    protected Map<String, Object> buildFilter(DemandSlots slots, SelectionScope scope) {
        // 存量缺该字段的点不命中，语义等同不可见
        return Map.of("clientVisible", true);
    }

    @Override
    protected int candidateFactor() {
        return CANDIDATE_FACTOR;
    }

    /**
     * 检索命中 → 展示单元（按渠道商铺货记录展开，同一商品最多 2 条在售来源）
     */
    @Override
    protected List<DisplayProduct> expand(List<VectorStoreGateway.VectorSearchResult> hits, DemandSlots slots) {
        Map<Long, VectorStoreGateway.VectorSearchResult> hitMap = new LinkedHashMap<>();
        for (VectorStoreGateway.VectorSearchResult hit : hits) {
            Long spuId = spuIdOf(hit);
            if (spuId != null) {
                hitMap.putIfAbsent(spuId, hit);
            }
        }
        if (hitMap.isEmpty()) {
            return new ArrayList<>();
        }
        List<ChannelGoodsRecord> records;
        try {
            records = channelGoodsApi.listListedRecords(new ArrayList<>(hitMap.keySet()), RECORD_QUERY_LIMIT);
        } catch (Exception e) {
            log.warn("导购在售来源查询失败: {}", e.getMessage());
            return new ArrayList<>();
        }
        if (CollUtil.isEmpty(records)) {
            return new ArrayList<>();
        }
        // 查询结果已按商品升序、同商品按售价升序，分组时直接截断到每个商品的上限
        Map<Long, List<ChannelGoodsRecord>> recordMap = new LinkedHashMap<>();
        for (ChannelGoodsRecord record : records) {
            List<ChannelGoodsRecord> spuRecords = recordMap.computeIfAbsent(record.spuId(), key -> new ArrayList<>());
            if (spuRecords.size() < MAX_SOURCE_PER_SPU) {
                spuRecords.add(record);
            }
        }
        // 按命中顺序展开，保证相似度高的商品排在前面
        List<DisplayProduct> items = new ArrayList<>();
        for (Map.Entry<Long, VectorStoreGateway.VectorSearchResult> entry : hitMap.entrySet()) {
            List<ChannelGoodsRecord> spuRecords = recordMap.get(entry.getKey());
            if (CollUtil.isEmpty(spuRecords)) {
                continue;
            }
            for (ChannelGoodsRecord record : spuRecords) {
                if (withinBudget(slots, record.sellPriceCent())) {
                    items.add(toDisplayProduct(entry.getValue(), record));
                }
            }
        }
        return items;
    }

    @Override
    protected String parseFailReply() {
        return ShoppingGuidePrompts.PARSE_FAIL_REPLY;
    }

    @Override
    protected String searchFailReply() {
        return ShoppingGuidePrompts.SEARCH_FAIL_REPLY;
    }

    @Override
    protected String emptyResultReply() {
        return ShoppingGuidePrompts.EMPTY_RESULT_REPLY;
    }

    @Override
    protected String fallbackAdvice() {
        return ShoppingGuidePrompts.FALLBACK_ADVICE;
    }

    /**
     * 每轮进入判定前沉淀用户意图（失败静默，不影响主流程）
     */
    @Override
    protected void beforeTurn(AiAgentChatReq req) {
        try {
            UserThinkPostDocument doc = new UserThinkPostDocument(
                    req.message(), null, null, null, req.accountId(), null, null,
                    INTENT_WEIGHT, LocalDateTime.now(), LocalDateTime.now());
            vectorStoreGateway.add(doc.collection(), List.of(doc.toEmbeddingText()),
                    doc.toMetadata(), List.of(doc.pointId()));
        } catch (Exception e) {
            log.warn("用户意图沉淀失败（不影响主流程）: {}", e.getMessage());
        }
    }

    /**
     * 记录售价是否落在用户预算内（未给预算时不过滤，售价缺失视为不出卡）
     *
     * @param slots         需求槽位
     * @param sellPriceCent 铺货记录售价（分）
     * @return 是否出卡
     */
    private static boolean withinBudget(DemandSlots slots, Long sellPriceCent) {
        if (sellPriceCent == null) {
            return false;
        }
        if (slots.priceMin() != null && sellPriceCent < slots.priceMin() * CENT_PER_YUAN) {
            return false;
        }
        return slots.priceMax() == null || sellPriceCent <= slots.priceMax() * CENT_PER_YUAN;
    }

    /**
     * 命中结果 + 铺货记录 → 展示单元（价格取该记录的渠道商售价）
     *
     * @param hit    检索命中（提供标题、品类、品牌与主图）
     * @param record 铺货记录
     * @return 展示单元
     */
    private static DisplayProduct toDisplayProduct(VectorStoreGateway.VectorSearchResult hit,
                                                   ChannelGoodsRecord record) {
        String title = ProductCardSupport.titleOf(hit);
        Object categoryName = hit.metadata().get("categoryName");
        Object brandName = hit.metadata().get("brandName");
        Map<String, Object> card = new LinkedHashMap<>();
        // 铺货记录 ID 是同商品多卡的唯一键，渠道商与门店供前端区分来源
        card.put("storeGoodsId", record.storeGoodsId());
        card.put("spuId", record.spuId());
        card.put("spuName", title);
        card.put("channelId", record.channelId());
        card.put("storeId", record.storeId());
        card.put("categoryName", categoryName);
        card.put("brandName", brandName);
        // 记录级单一售价：两侧同填，前端按区间读取不会失效
        card.put("priceMinCent", record.sellPriceCent());
        card.put("priceMaxCent", record.sellPriceCent());
        card.put("priceLabel", "售价");
        card.put("mainImageUrl", hit.metadata().get("mainImageUrl"));
        return new DisplayProduct(title, LlmJsonSupport.str(categoryName), LlmJsonSupport.str(brandName),
                ProductCardSupport.priceYuan(record.sellPriceCent()), card);
    }

    /**
     * 命中结果的商品 ID（优先取元数据，缺失时退化解析业务点 ID）
     *
     * @param hit 检索命中
     * @return 商品 ID，无法解析返回 null
     */
    private static Long spuIdOf(VectorStoreGateway.VectorSearchResult hit) {
        Object value = hit.metadata().get("spuId");
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.valueOf(hit.id());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}