package com.newzkl.platform.base.biz.ai.domain.agent.strategy.selection;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SelectionScopeApi;
import com.newzkl.platform.base.biz.ai.domain.agent.support.DemandSlots;
import com.newzkl.platform.base.biz.ai.domain.agent.support.LlmJsonSupport;
import com.newzkl.platform.base.biz.ai.domain.agent.support.PriceView;
import com.newzkl.platform.base.biz.ai.domain.agent.strategy.AbsRetrievalChatStrategy;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PalletScopeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 选品助手策略（渠道商，需求澄清 → 确认 → 范围内检索）
 *
 * <p>必要信息为商品品类与价格区间，缺则追问、齐则复述待确认、确认后检索</p>
 * <p>范围硬约束：检索前实时查渠道商选品范围，绑定市场时以可选商品作前置过滤，
 * 无范围限制时按全量商品池检索；两条路径都只检索未被下架的商品</p>
 * <p>范围规模：绑定市场的可选商品数超告警阈值只留痕，超熔断阈值直接回收敛话术，不下发检索</p>
 * <p>容错口径：范围查询失败、范围为空、检索异常、空结果均短路返回对应话术</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class SelectionChatStrategy extends AbsRetrievalChatStrategy {

    /** 触发检索的动作名
     */
    private static final String ACTION_SEARCH = "SEARCH";

    /** 合法动作白名单
     */
    private static final Set<String> ALLOWED_ACTIONS = Set.of("ASK", "SUMMARIZE", ACTION_SEARCH);

    /** 范围规模告警阈值（超过只告警，检索照常）
     */
    private static final int SCOPE_WARN_SIZE = 2000;

    /** 范围规模熔断阈值（超过不下发检索，直接回收敛话术）
     */
    private static final int SCOPE_GUARD_SIZE = 20000;

    private final SelectionScopeApi selectionScopeApi;

    public SelectionChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory,
                                 VectorStoreGateway vectorStoreGateway, SelectionScopeApi selectionScopeApi) {
        super(chatGateway, chatMemory, vectorStoreGateway);
        this.selectionScopeApi = selectionScopeApi;
    }

    @Override
    public AiAgentType agentType() {
        return AiAgentType.SELECTION;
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
    protected SelectionScope resolveScope(Long accountId) {
        return selectionScopeApi.querySelectionScope(accountId);
    }

    @Override
    protected String emptyScopeReply() {
        return SelectionPrompts.EMPTY_SCOPE_REPLY;
    }

    /**
     * 绑定市场商品过多时收敛提示（全平台范围无商品集，不参与判断）
     *
     * <p>告警阈值只留痕，熔断阈值直接回收敛话术且不下发检索</p>
     *
     * @param scope 检索范围
     * @return 熔断话术，返回 null 表示继续检索
     */
    @Override
    protected String scopeGuardReply(SelectionScope scope) {
        if (scope == null || scope.scope() != PalletScopeEnum.Scope.BIND_MARKET) {
            return null;
        }
        int size = scope.spuIds().size();
        if (size >= SCOPE_GUARD_SIZE) {
            log.error("选品范围过大已熔断 size={} guard={}", size, SCOPE_GUARD_SIZE);
            return SelectionPrompts.SCOPE_TOO_LARGE_REPLY;
        }
        if (size >= SCOPE_WARN_SIZE) {
            log.warn("选品范围偏大 size={} warn={}", size, SCOPE_WARN_SIZE);
        }
        return null;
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
     * 槽位与范围 → 过滤条件（仅未下架商品 + 绑定市场附可选商品范围，价格区间按元转分）
     */
    @Override
    protected Map<String, Object> buildFilter(DemandSlots slots, SelectionScope scope) {
        Map<String, Object> filter = new LinkedHashMap<>();
        // 已下架商品不进入选品池；存量缺该字段的点不命中，等同不可选
        filter.put("spuSaleable", true);
        if (scope != null && scope.scope() == PalletScopeEnum.Scope.BIND_MARKET) {
            filter.put("spuId", scope.spuIds());
        }
        filter.putAll(super.buildFilter(slots, scope));
        return filter;
    }
}