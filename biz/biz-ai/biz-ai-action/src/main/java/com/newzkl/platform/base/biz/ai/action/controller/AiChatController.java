package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.application.agent.service.AgentChatService;
import com.newzkl.platform.base.biz.ai.domain.agent.AiSessionDomain;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.chat.AiChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.opening.AiOpeningReq;
import com.newzkl.platform.base.biz.ai.model.opening.AiOpeningRes;
import com.newzkl.platform.base.biz.ai.model.session.AiSession;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI 对话 SSE 端点（按 AgentType 拆分独立入口，做身份限制与 SSE 接线）
 *
 * <p>身份规则由 {@link RoleLimit} 声明：有明确身份语义的入口只放行对应身份，
 * 未声明身份规则的入口只做登录校验</p>
 *
 * @author KC
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class AiChatController {

    private static final String FALLBACK_ERROR = "回答生成失败，请稍后重试";

    private final AgentChatService agentChatService;
    private final AiSessionDomain sessionDomain;

    /**
     * AI 开场白 + 会话分配（不调 AI，零 token 消耗）
     *
     * <p>进入对话页时调用：按账号+Agent+端分配会话（已有则幂等复用），
     * 返回该 Agent 的静态开场白；未登录时不建会话</p>
     */
    @PostMapping("/opening")
    public PlatformResult<AiOpeningRes> opening(@Valid @RequestBody AiOpeningReq req) {
        AiAgentType type = AiAgentType.getByPrefix(req.agentType());
        if (type == null) {
            type = AiAgentType.GENERAL_ASSISTANT;
        }
        AiSession session = sessionDomain.resolve(
                SecurityUtils.getAccountId(), type, SecurityUtils.getClient(), null);
        return PlatformResult.success(new AiOpeningRes(
                session != null ? session.sessionId() : null,
                type.getPathPrefix(),
                type.getOpening()
        ));
    }

    /**
     * 清空对话（清空当前账号、当前 Agent、当前端的历史记忆并重建会话）
     *
     * <p>供前端"新对话"使用：返回新会话 ID 与该 Agent 的静态开场白</p>
     */
    @PostMapping("/chat/clear")
    public PlatformResult<AiOpeningRes> clear(@Valid @RequestBody AiOpeningReq req) {
        AiAgentType type = AiAgentType.getByPrefix(req.agentType());
        if (type == null) {
            type = AiAgentType.GENERAL_ASSISTANT;
        }
        AiSession session = sessionDomain.reset(
                SecurityUtils.getAccountId(), type, SecurityUtils.getClient());
        if (session == null) {
            return PlatformResult.fail("请先登录");
        }
        return PlatformResult.success(new AiOpeningRes(
                session.sessionId(),
                type.getPathPrefix(),
                type.getOpening()
        ));
    }

    /** BI 助理 */
    @RoleLimit(value = {AccountEnum.Identity.PLATFORM, AccountEnum.Identity.EMP, AccountEnum.Identity.CHANNEL, AccountEnum.Identity.SUPPLIER})
    @PostMapping(value = "/bi/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter biStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.BI_ASSISTANT, req);
    }

    /** 选品助手（渠道商） */
    @RoleLimit(value = {AccountEnum.Identity.CHANNEL})
    @PostMapping(value = "/selection/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter selectionStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.SELECTION, req);
    }

    /** 购物导购（会员消费者） */
    @RoleLimit(value = {AccountEnum.Identity.MEMBER})
    @PostMapping(value = "/shopping/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter shoppingStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.SHOPPING_GUIDE, req);
    }

    /** 上品助手（供应商） */
    @RoleLimit(value = {AccountEnum.Identity.SUPPLIER})
    @PostMapping(value = "/listing/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter listingStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.LISTING, req);
    }

    /** 通用助理（兜底） */
    @PostMapping(value = "/assistant/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter assistantStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiAgentType.GENERAL_ASSISTANT, req);
    }

    /**
     * SSE 接线：解析会话并下发首帧，再订阅对话用例的增量流，转发为 delta/markdown/products/done 事件
     */
    private AiSseEmitter doStream(AiAgentType type, AiChatReq req) {
        AiSseEmitter sse = new AiSseEmitter(120_000L);

        Long accountId = SecurityUtils.getAccountId();
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        AccountEnum.Client client = SecurityUtils.getClient();

        sse.submit(() -> {
            try {
                if (accountId == null) {
                    sse.sendError("请先登录");
                    sse.sendDone();
                    return;
                }
                AiSession session = sessionDomain.resolve(accountId, type, client, req.sessionId());
                sse.sendSession(session.sessionId());
                agentChatService.chatStream(new AiAgentChatReq(
                                type, req.message(), session.sessionId(), accountId, identity, client))
                        .subscribe(
                                chunk -> sendDelta(sse, chunk),
                                e -> {
                                    log.error("AI 流式对话失败: agentType={}", type, e);
                                    try {
                                        sse.sendError(clientMessage(e));
                                    } catch (Exception ignored) {
                                    }
                                    sse.sendDone();
                                },
                                () -> {
                                    try {
                                        sse.sendMarkdown(sse.getAccumulated());
                                    } catch (Exception ignored) {
                                    }
                                    sse.sendDone();
                                }
                        );
            } catch (Exception e) {
                log.error("SSE 流式对话异常: agentType={}", type, e);
                try {
                    sse.sendError(FALLBACK_ERROR);
                } catch (Exception ignored) {
                }
                sse.sendDone();
            }
        });

        return sse;
    }

    /**
     * 错误帧文案（仅业务异常透出原文，其余统一兜底，避免暴露系统内部信息）
     */
    private String clientMessage(Throwable e) {
        return e instanceof BusinessException ? e.getMessage() : FALLBACK_ERROR;
    }

    /**
     * 转发单个增量（商品卡片优先下发，空文本跳过）
     */
    private void sendDelta(AiSseEmitter sse, AiChatChunk chunk) {
        try {
            if (chunk.products() != null && !chunk.products().isEmpty()) {
                sse.sendProducts(chunk.products());
            }
            String content = chunk.content() != null ? chunk.content() : "";
            if (!content.isEmpty()) {
                sse.sendDelta(content);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
