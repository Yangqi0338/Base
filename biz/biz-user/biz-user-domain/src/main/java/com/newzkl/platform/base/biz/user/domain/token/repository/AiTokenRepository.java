package com.newzkl.platform.base.biz.user.domain.token.repository;

import com.newzkl.platform.base.biz.user.model.token.AiTokenAccountVO;
import java.util.Optional;

/**
 * AI Token 账户 Repository
 *
 * @author KC
 */
public interface AiTokenRepository {

    Optional<AiTokenAccountVO> findByAccountId(Long accountId);

    void addAmount(Long accountId, Long amount);

    void subAmount(Long accountId, Long amount);

    /**
     * 写动账日志（ai_token_log）
     *
     * @param action PURCHASE / CHAT / EMBEDDING / IMAGE / VIDEO
     */
    void insertLog(Long accountId, Long amount, String action, String remark);
}
