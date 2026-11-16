package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;

import com.newzkl.platform.base.biz.ai.application.agent.service.AgentChatService;
import com.newzkl.platform.base.biz.ai.domain.agent.AiSessionDomain;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.chat.AiChatReq;
import com.newzkl.platform.base.biz.ai.model.opening.AiOpeningReq;
import com.newzkl.platform.base.biz.ai.model.opening.AiOpeningRes;
import com.newzkl.platform.base.biz.ai.model.session.AiSession;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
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
import reactor.core.publisher.BaseSubscriber;

/**
 * AI文本对话
 *
 * <p>端规则由 {@link RoleLimit} 声明：有明确端语义的入口只放行对应端，
 * 未声明端规则的入口只做登录校验</p>
 *
 * @author KC
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai/chat")
public class AiChatController {

    private static final String FALLBACK_ERROR = "回答生成失败，请稍后重试";

    /**
     * 经营助手 SSE 超时（毫秒）：覆盖联网检索、思考与长报告生成
     */
    private static final long BI_SSE_TIMEOUT_MS = 600_000L;

    private final AgentChatService agentChatService;
    private final AiSessionDomain sessionDomain;

    /**
     * AI 开场白 + 会话分配
     *
     * <p>进入对话页时调用：按账号+Agent+端分配会话（已有则幂等复用），
     * 返回该 Agent 的静态开场白；未登录时不建会话</p>
     */
    @PostMapping("/opening")
    @ApiPending
    public PlatformResult<AiOpeningRes> opening(@Valid @RequestBody AiOpeningReq req) {
        AiEnum.AgentType type = agentType(req.getAgentType());
        AccountEnum.Client client = SecurityUtils.getClient();
        AiSession session = sessionDomain.resolve(
                SecurityUtils.getAccountId(), type, client, null);
        return PlatformResult.success(new AiOpeningRes(
                session != null ? session.getSessionId() : null,
                type.getPathPrefix(),
                type.getOpening(client)
        ));
    }

    /**
     * 清空对话（清空当前账号、当前 Agent、当前端的历史记忆并重建会话）
     *
     * <p>供前端"新对话"使用：返回新会话 ID 与该 Agent 的静态开场白</p>
     */
    @PostMapping("/clear")
    @ApiPending
    public PlatformResult<AiOpeningRes> clear(@Valid @RequestBody AiOpeningReq req) {
        AiEnum.AgentType type = agentType(req.getAgentType());
        AccountEnum.Client client = SecurityUtils.getClient();
        AiSession session = sessionDomain.reset(
                SecurityUtils.getAccountId(), type, client);
        if (session == null) {
            return PlatformResult.fail("请先登录");
        }
        return PlatformResult.success(new AiOpeningRes(
                session.getSessionId(),
                type.getPathPrefix(),
                type.getOpening(client)
        ));
    }

    /**
     * 经营助手（各身份通用）
     */
    @RoleLimit(client = {AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.SUPPLIER})
    @PostMapping(value = "/bi", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ApiPending
    public SseEmitter biStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiEnum.AgentType.BI_ASSISTANT, req);
    }

    /**
     * 选品助手（渠道商）
     */
    @RoleLimit(client = {AccountEnum.Client.CHANNEL})
    @PostMapping(value = "/selection", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ApiPending
    public SseEmitter selectionStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiEnum.AgentType.SELECTION, req);
    }

    /**
     * 购物导购（会员消费者）
     */
    @RoleLimit(client = {AccountEnum.Client.USER})
    @PostMapping(value = "/shopping", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ApiPending
    public SseEmitter shoppingStream(@Valid @RequestBody AiChatReq req) {
        return doStream(AiEnum.AgentType.SHOPPING_GUIDE, req);
    }

    /**
     * SSE 接线：解析会话并下发首帧，再订阅对话用例的增量流，转发为 delta/markdown/products/done 事件
     */
    private AiSseEmitter doStream(AiEnum.AgentType type, AiChatReq req) {
        AiSseEmitter sse = type == AiEnum.AgentType.BI_ASSISTANT
                ? new AiSseEmitter(BI_SSE_TIMEOUT_MS)
                : new AiSseEmitter();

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
                AiSession session = sessionDomain.resolve(accountId, type, client, req.getSessionId());
                sse.sendSession(session.getSessionId());
                BaseSubscriber<AiChatChunk> subscriber = streamSubscriber(sse, type);
                sse.bindSubscription(subscriber);
                if (subscriber.isDisposed()) {
                    return;
                }
                agentChatService.chatStream(new AiAgentChatReq(
                                type, req.getMessage(), session.getSessionId(), accountId, identity, client))
                        .subscribe(subscriber);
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

    private BaseSubscriber<AiChatChunk> streamSubscriber(AiSseEmitter sse, AiEnum.AgentType type) {
        return new BaseSubscriber<>() {
            @Override
            protected void hookOnNext(AiChatChunk chunk) {
                try {
                    // 思考内容与商品卡片优先下发，空文本由发射器跳过
                    sse.sendThinking(chunk.thinking());
                    sse.sendProducts(chunk.products());
                    sse.sendDelta(chunk.content());
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            protected void hookOnError(Throwable error) {
                log.error("AI 流式对话失败: agentType={}", type, error);
                try {
                    // 仅业务异常透出原文，其余统一兜底，避免暴露系统内部信息
                    sse.sendError(error instanceof BusinessException ? error.getMessage() : FALLBACK_ERROR);
                } catch (Exception ignored) {
                }
                sse.sendDone();
            }

            @Override
            protected void hookOnComplete() {
                try {
                    sse.sendMarkdown(sse.getAccumulated());
                } catch (Exception ignored) {
                }
                sse.sendDone();
            }
        };
    }

    /**
     * 请求参数 → Agent 类型（不支持的类型直接拒绝）
     */
    private AiEnum.AgentType agentType(String agentType) {
        AiEnum.AgentType type = AiEnum.AgentType.getByPrefix(agentType);
        ThrowsException.isTrue(type == null, BaseErrorCode.PARAM.getCode(), "不支持的 Agent 类型");
        return type;
    }
}
