package com.newzkl.platform.base.biz.ai.domain.agent;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiSessionStore;
import com.newzkl.platform.base.biz.ai.model.session.AiSession;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI 会话领域服务（会话解析、活跃登记与回答占用）
 *
 * <p>同一账号、同一 Agent、同一端只保留一个活跃会话，重复进入对话页复用既有会话
 * <p>传入的会话 ID 失效（过期或服务已重启）时静默新建，不向上抛错
 *
 * @author Reach
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiSessionDomain {

    private final AiSessionStore sessionStore;
    private final AiChatMemory chatMemory;

    /**
     * 解析会话（有则复用，无则新建）
     *
     * @param accountId 账号 ID（为空视为未登录，返回 null）
     * @param agentType Agent 类型
     * @param client    端
     * @param sessionId 客户端携带的会话 ID（可为空或已失效）
     * @return 有效会话快照，未登录时返回 null
     */
    public AiSession resolve(Long accountId, AiEnum.AgentType agentType, AccountEnum.Client client, String sessionId) {
        if (accountId == null) {
            return null;
        }
        AiSession session = sessionStore.find(sessionId);
        if (session == null) {
            session = sessionStore.findByKey(accountId, agentType, client);
        }
        if (session == null) {
            session = sessionStore.create(accountId, agentType, client);
        }
        return session;
    }

    /**
     * 重置会话（清空该账号、Agent、端的对话记忆并新建会话）
     *
     * @param accountId 账号 ID（为空视为未登录，返回 null）
     * @param agentType Agent 类型
     * @param client    端
     * @return 新建的会话快照，未登录时返回 null
     */
    public AiSession reset(Long accountId, AiEnum.AgentType agentType, AccountEnum.Client client) {
        if (accountId == null) {
            return null;
        }
        AiSession current = sessionStore.findByKey(accountId, agentType, client);
        if (current != null) {
            chatMemory.clear(current.getSessionId());
            sessionStore.invalidate(current.getSessionId());
            log.debug("会话重置: accountId={}, agentType={}, 旧sessionId={}", accountId, agentType, current.getSessionId());
        }
        return sessionStore.create(accountId, agentType, client);
    }

    /**
     * 登记会话活跃（刷新活跃时间并累加对话轮次）
     *
     * @param sessionId 会话 ID（为空时跳过）
     */
    public void activate(String sessionId) {
        if (isBlank(sessionId)) {
            return;
        }
        sessionStore.touch(sessionId);
    }

    /**
     * 抢占会话的回答权（同一会话同时只允许一轮回答）
     *
     * @param sessionId 会话 ID（为空时跳过）
     * @throws BusinessException 会话已在回答中
     */
    public void occupy(String sessionId) {
        if (isBlank(sessionId)) {
            return;
        }
        ThrowsException.isFalse(sessionStore.occupy(sessionId), BaseErrorCode.BUSY.getCode(), "正在回答中，请稍候");
    }

    /**
     * 释放会话的回答权（失败只记日志，不影响主流程）
     *
     * @param sessionId 会话 ID（为空时跳过）
     */
    public void release(String sessionId) {
        if (isBlank(sessionId)) {
            return;
        }
        try {
            sessionStore.release(sessionId);
        } catch (Exception e) {
            log.warn("会话回答权释放失败: sessionId={}, {}", sessionId, e.getMessage());
        }
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}