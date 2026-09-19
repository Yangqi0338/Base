package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.domain.agent.AiAgentChatDomain;
import com.newzkl.platform.base.biz.ai.model.agent.AiAgentChatReq;
import com.newzkl.platform.base.biz.ai.model.bi.AiChatReq;
import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.biz.ai.model.opening.AiOpeningReq;
import com.newzkl.platform.base.biz.ai.model.opening.AiOpeningRes;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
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
 * AI 对话 SSE 端点（按 AgentType 拆分独立入口，仅做登录校验与 SSE 接线）
 *
 * @author KC
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai")
public class AiChatController {

    private final AiAgentChatDomain agentChatDomain;

    /**
     * AI 开场白 + 会话分配（不调 AI，零 token 消耗）
     *
     * <p>进入对话页时调用：分配 sessionId（雪花，无状态，仅作计量/日志关联），
     * 返回该 Agent 的静态开场白。</p>
     */
    @PostMapping("/opening")
    public PlatformResult<AiOpeningRes> opening(@Valid @RequestBody AiOpeningReq req) {
        AiAgentType type = AiAgentType.getByPrefix(req.agentType());
        if (type == null) {
            type = AiAgentType.GENERAL_ASSISTANT;
        }
        return PlatformResult.success(new AiOpeningRes(
                String.valueOf(SnowflakeGenerator.getSnowflakeId()),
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

    /**
     * SSE 接线：订阅领域服务的增量流，转发为 delta/markdown/done 事件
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
                agentChatDomain.chatStream(new AiAgentChatReq(
                                type, req.message(), req.sessionId(), accountId, identity, client))
                        .subscribe(
                                chunk -> sendDelta(sse, chunk),
                                e -> {
                                    try {
                                        sse.sendError(e.getMessage());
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
                    sse.sendError(e.getMessage());
                } catch (Exception ignored) {
                }
                sse.sendDone();
            }
        });

        return sse;
    }

    /**
     * 转发单个增量（空内容跳过）
     */
    private void sendDelta(AiSseEmitter sse, AiChatChunk chunk) {
        try {
            String content = chunk.content() != null ? chunk.content() : "";
            if (!content.isEmpty()) {
                sse.sendDelta(content);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
