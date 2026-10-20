package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiCallLogRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiCallLogDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiCallLogDO;
import com.newzkl.platform.base.biz.ai.model.metering.AiCallRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * AI 调用日志仓储实现（落调用日志表）
 *
 * <p>落库失败只打日志，不影响主流程</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiCallLogRepositoryImpl extends RepositorySupport implements AiCallLogRepository {

    /** 错误信息入库长度上限
     */
    private static final int ERROR_MESSAGE_MAX_LENGTH = 500;

    /** 对话调用类型标识
     */
    private static final String CALL_TYPE_CHAT = "CHAT";

    private final AiCallLogDAO aiCallLogDAO;

    @Override
    public void save(AiCallRecord record) {
        long total = (record.getPromptTokens() != null ? record.getPromptTokens() : 0L)
                + (record.getOutputTokens() != null ? record.getOutputTokens() : 0L);
        try {
            AiCallLogDO callLog = new AiCallLogDO();
            callLog.setAccountId(record.getAccountId());
            callLog.setIdentity(record.getIdentity());
            callLog.setClient(record.getClient());
            callLog.setAgentType(record.getAgentType());
            callLog.setSessionId(record.getSessionId());
            callLog.setCallId(record.getCallId());
            callLog.setCallType(CALL_TYPE_CHAT);
            callLog.setInputTokens(record.getPromptTokens());
            callLog.setOutputTokens(record.getOutputTokens());
            callLog.setTotalTokens(total);
            callLog.setDurationMs(record.getDurationMs());
            callLog.setSuccess(record.isSuccess());
            callLog.setErrorMessage(truncateError(record.getErrorMessage()));
            aiCallLogDAO.insert(callLog);
        } catch (Exception e) {
            log.warn("AI 调用日志落库失败: accountId={} agentType={}, {}",
                    record.getAccountId(), record.getAgentType(), e.getMessage());
        }
    }

    /**
     * 错误信息截断（避免超长文本撑爆字段）
     */
    private String truncateError(String errorMessage) {
        return errorMessage != null && errorMessage.length() > ERROR_MESSAGE_MAX_LENGTH
                ? errorMessage.substring(0, ERROR_MESSAGE_MAX_LENGTH) : errorMessage;
    }
}