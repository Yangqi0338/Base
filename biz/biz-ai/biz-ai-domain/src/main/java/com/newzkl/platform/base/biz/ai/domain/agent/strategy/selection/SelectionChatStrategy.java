package com.newzkl.platform.base.biz.ai.domain.agent.strategy.selection;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.MarketGoodsApi;
import com.newzkl.platform.base.biz.ai.domain.agent.support.DemandSlots;
import com.newzkl.platform.base.biz.ai.domain.agent.support.LlmJsonSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.support.PriceView;
import com.newzkl.platform.base.biz.ai.domain.agent.support.RetrievalSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.strategy.AbsRetrievalChatStrategy;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 选品助手策略（渠道商，需求澄清 → 确认 → 全平台召回 + 绑定市场回筛）
 *
 * <p>必要信息为商品品类与价格区间，缺则追问、齐则复述待确认、确认后检索</p>
 * <p>检索口径：向量库只承载平台审核通过且在架的商品，故向量侧只带价格条件；
 * 范围硬约束改在召回后执行——带账户与召回命中的商品集合做定向回筛，排除非绑定市场商品，全平台时不过滤</p>
 * <p>容错口径：范围回筛失败、检索异常、空结果均短路返回对应话术</p>
 *
 * @author KC
 */
@Component
public class SelectionChatStrategy extends AbsRetrievalChatStrategy {

    /**
     * 触发检索的动作名
     */
    private static final String ACTION_SEARCH = "SEARCH";

    /**
     * 合法动作白名单
     */
    private static final Set<String> ALLOWED_ACTIONS = Set.of("ASK", "SUMMARIZE", ACTION_SEARCH);

    /**
     * 候选过采样倍数（价格与市场归属两重条件都在召回后生效，需放大候选量）
     */
    private static final int CANDIDATE_FACTOR = 5;

    private final MarketGoodsApi marketGoodsApi;

    public SelectionChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory,
                                 VectorStoreGateway vectorStoreGateway, MarketGoodsApi marketGoodsApi) {
        super(chatGateway, chatMemory, vectorStoreGateway);
        this.marketGoodsApi = marketGoodsApi;
    }

    @Override
    public AiEnum.AgentType agentType() {
        return AiEnum.AgentType.SELECTION;
    }

    @Override
    protected String logTag() {
        return "选品";
    }

    @Override
    protected String turnPrompt() {
        return SelectionPrompts.TURN_SYSTEM_PROMPT;
    }

    @Override
    protected String advicePrompt() {
        return SelectionPrompts.ADVICE_SYSTEM_PROMPT;
    }

    @Override
    protected String adviceInstruction() {
        return SelectionPrompts.ADVICE_INSTRUCTION;
    }

    @Override
    protected String priceLabel() {
        return SelectionPrompts.PRICE_LABEL;
    }

    /**
     * 价格口径：渠道商看平台设置的供货价
     */
    @Override
    protected PriceView priceView() {
        return PriceView.supply();
    }

    @Override
    protected String searchAction() {
        return ACTION_SEARCH;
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
        Long priceMin = slots.getLong("priceMin");
        Long priceMax = slots.getLong("priceMax");
        // 模型给了价格却解析不出数值（如 "100元"）：交模板追问，不静默丢价
        if ((priceMin == null && LlmJsonSupport.hasValue(slots, "priceMin"))
                || (priceMax == null && LlmJsonSupport.hasValue(slots, "priceMax"))) {
            return null;
        }
        // 选品只采集商品品类与价格区间，人群/场景/风格暂不参与
        return new DemandSlots(slots.getStr("category"), priceMin, priceMax, null, null, null);
    }

    @Override
    protected String priceParseFailReply() {
        return SelectionPrompts.PRICE_PARSE_FAIL_REPLY;
    }

    @Override
    protected int candidateFactor() {
        return CANDIDATE_FACTOR;
    }

    @Override
    protected SelectionScope resolveScope(Long accountId, List<Long> recalledSpuIds) {
        return marketGoodsApi.filterBySelectionScope(accountId, recalledSpuIds);
    }

    @Override
    protected String emptyScopeReply() {
        return SelectionPrompts.EMPTY_SCOPE_REPLY;
    }

    @Override
    protected String scopeFailReply() {
        return SelectionPrompts.SCOPE_FAIL_REPLY;
    }

    @Override
    protected String parseFailReply() {
        return SelectionPrompts.PARSE_FAIL_REPLY;
    }

    @Override
    protected String searchFailReply() {
        return SelectionPrompts.SEARCH_FAIL_REPLY;
    }

    @Override
    protected String emptyResultReply() {
        return SelectionPrompts.EMPTY_RESULT_REPLY;
    }

    @Override
    protected String fallbackAdvice() {
        return SelectionPrompts.FALLBACK_ADVICE;
    }

    /**
     * 召回结果 → 可选商品（绑定市场时按回筛出的可选子集过滤，全平台时原样返回）
     *
     * @param hits  去重后的召回结果
     * @param slots 需求槽位
     * @param scope 范围回筛结果，spuIds 为候选中可选的子集
     * @return 属于选品范围的召回结果
     */
    @Override
    protected List<VectorStoreGateway.VectorSearchResult> postRecallFilter(
            List<VectorStoreGateway.VectorSearchResult> hits, DemandSlots slots, SelectionScope scope) {
        if (scope == null || scope.getPalletScope() != ChannelEnum.PalletScope.BIND_MARKET) {
            return hits;
        }
        Set<Long> selectableIds = new HashSet<>(scope.getSpuIds());
        return hits.stream()
                .filter(hit -> selectableIds.contains(RetrievalSupport.spuIdOf(hit)))
                .toList();
    }
}