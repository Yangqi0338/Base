package com.newzkl.platform.base.biz.ai.infrastructure.metering;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiTokenApi;
import com.newzkl.platform.base.biz.ai.domain.metering.AiMeteringDomain;
import com.newzkl.platform.base.biz.ai.infrastructure.metering.dao.AiCallLogDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.metering.entity.AiCallLogDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI 调用计量实现：先落 ai_call_log，再按 totalTokens 扣 AiToken
 *
 * <p>计量/扣费失败只打日志，不影响主流程（宁可漏扣，不可断聊）。</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiMeteringDomainImpl implements AiMeteringDomain {

    private final AiCallLogDAO aiCallLogDAO;
    private final AiTokenApi aiTokenApi;

    @Override
    public void recordChat(Long accountId, String identity, String client, String agentType, String sessionId,
                           Long promptTokens, Long outputTokens, long durationMs, boolean success, String errorMessage) {
        long total = (promptTokens != null ? promptTokens : 0L) + (outputTokens != null ? outputTokens : 0L);
        try {
            AiCallLogDO callLog = new AiCallLogDO();
            callLog.setAccountId(accountId);
            callLog.setIdentity(identity);
            callLog.setClient(client);
            callLog.setAgentType(agentType);
            callLog.setSessionId(sessionId);
            callLog.setCallType("CHAT");
            callLog.setInputTokens(promptTokens);
            callLog.setOutputTokens(outputTokens);
            callLog.setTotalTokens(total);
            callLog.setDurationMs(durationMs);
            callLog.setSuccess(success);
            callLog.setErrorMessage(errorMessage != null && errorMessage.length() > 500
                    ? errorMessage.substring(0, 500) : errorMessage);
            aiCallLogDAO.insert(callLog);
        } catch (Exception e) {
            log.warn("AI 调用日志落库失败: accountId={} agentType={}, {}", accountId, agentType, e.getMessage());
        }

        if (success && total > 0) {
            aiTokenApi.consume(accountId, total, "CHAT",
                    agentType + (sessionId != null ? ":" + sessionId : ""));
        }
    }
}
