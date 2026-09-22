package com.newzkl.platform.base.biz.ai.domain.agent.strategy.shopping;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.biz.ai.domain.agent.support.DemandSlots;
import com.newzkl.platform.base.biz.ai.domain.agent.support.PriceView;
import com.newzkl.platform.base.biz.ai.domain.agent.strategy.AbsRetrievalChatStrategy;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.document.UserThinkPostDocument;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 购物导购策略（会员消费者，轻量意图澄清 → 检索 → 商品卡片 + 导购话术）
 *
 * <p>轻量化口径（对比选品助手）：无必要槽位，未提预算不做价格过滤，无总结确认环节，反馈即迭代重新推荐，
 * 且完全无方向时最多追问一轮（靠对话历史重放判定）</p>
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

    public ShoppingGuideChatStrategy(AiChatGateway chatGateway, AiChatMemory chatMemory,
                                     VectorStoreGateway vectorStoreGateway) {
        super(chatGateway, chatMemory, vectorStoreGateway);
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
     * 价格口径：消费者只看销售价，供货价不得下发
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
}