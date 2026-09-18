package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.action.controller.strategy.AiAssistantStrategy;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.ai.model.bi.AiChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.opening.AiOpeningReq;
import com.newzkl.platform.base.biz.ai.model.opening.AiOpeningRes;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI 对话 SSE 端点（按 AgentType 拆分独立入口）
 *
 * @author KC
 */
@Slf4j
@RestController
@RequestMapping("/ai")
public class AiChatController {

    private final Map<AiAgentType, AiAssistantStrategy> strategyMap;
    private final AiTokenApi aiTokenApi;

    public AiChatController(List<AiAssistantStrategy> strategies, AiTokenApi aiTokenApi) {
        this.strategyMap = strategies.stream()
                .collect(Collectors.toMap(AiAssistantStrategy::agentType, Function.identity()));
        this.aiTokenApi = aiTokenApi;
    }

    /**
     * AI 开场白 + 会话分配（不调 AI，零 token 消耗）
     *
     * <p>进入对话页时调用：分配 sessionId（雪花，无状态，仅作计量/日志关联），
     * 返回该 Agent 的静态开场白和当前剩余算力。余额 ≤ 0 时返回失败，前端拦截进聊。</p>
     */
    @PostMapping("/opening")
    public PlatformResult<AiOpeningRes> opening(@Valid @RequestBody AiOpeningReq req) {
        Long accountId = SecurityUtils.getAccountId();
        AiAgentType type = AiAgentType.getByPrefix(req.agentType());
        if (type == null) {
            type = AiAgentType.GENERAL_ASSISTANT;
        }
        Long remaining = aiTokenApi.getRemaining(accountId);
        if (remaining == null || remaining <= 0) {
            return PlatformResult.fail("AI 算力不足，请先充值后再使用");
        }
        return PlatformResult.success(new AiOpeningRes(
                String.valueOf(SnowflakeGenerator.getSnowflakeId()),
                type.getPathPrefix(),
                type.getOpening(),
                remaining
        ));
    }

    /** BI 助理 */
    @PostMapping(value = "/bi/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter biStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.BI_ASSISTANT, req);
    }

    /** 选品助手（渠道商） */
    @PostMapping(value = "/selection/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter selectionStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.SELECTION, req);
    }

    /** 购物导购（会员消费者） */
    @PostMapping(value = "/shopping/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter shoppingStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.SHOPPING_GUIDE, req);
    }

    /** 上品助手（供应商） */
    @PostMapping(value = "/listing/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter listingStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.LISTING, req);
    }

    /** 通用助理（兜底） */
    @PostMapping(value = "/assistant/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter assistantStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.GENERAL_ASSISTANT, req);
    }

    private AiSseEmitter doStream(AiAgentType type, AiChatReq req) {
        AiSseEmitter sse = new AiSseEmitter(120_000L);

        AiAssistantStrategy strategy = strategyMap.get(type);
        if (strategy == null) {
            try {
                sse.sendError("未注册的 AgentType: " + type);
                sse.sendDone();
            } catch (Exception ignored) {}
            return sse;
        }

        Long accountId = SecurityUtils.getAccountId();
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        AccountEnum.Client client = SecurityUtils.getClient();

        try {
            strategy.stream(sse, req.message(), req.sessionId(), accountId, identity, client);
        } catch (Exception e) {
            log.error("SSE 流式对话异常: agentType={}", type, e);
            try {
                sse.sendError(e.getMessage());
                sse.sendDone();
            } catch (Exception ignored) {}
        }

        return sse;
    }
}
