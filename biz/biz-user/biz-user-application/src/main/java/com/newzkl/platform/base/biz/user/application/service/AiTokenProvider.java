package com.newzkl.platform.base.biz.user.application.service;

import com.newzkl.platform.base.biz.user.domain.token.AiTokenDomain;
import com.newzkl.platform.base.biz.user.facade.AiTokenFacade;
import com.newzkl.platform.base.biz.user.model.token.AiTokenAccountVO;
import com.newzkl.platform.base.biz.user.model.token.req.ConsumeTokenReq;
import com.newzkl.platform.base.biz.user.model.token.req.PurchaseTokenReq;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * AI Token Facade 实现（单体直注 domain；拆微服务时由 RpcReference 链切 Dubbo）
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class AiTokenProvider implements AiTokenFacade {

    private final AiTokenDomain aiTokenDomain;

    @Override
    public Long getRemaining(Long accountId) {
        if (accountId == null) {
            return 0L;
        }
        return aiTokenDomain.getBalanceOrEmpty(accountId)
                .map(AiTokenAccountVO::remainingToken)
                .orElse(0L);
    }

    @Override
    public boolean hasEnough(Long accountId) {
        return accountId != null && aiTokenDomain.hasEnough(accountId, 1L);
    }

    @Override
    public void consume(Long accountId, Long amount, String action, String remark) {
        if (accountId == null || amount == null || amount <= 0) {
            return;
        }
        aiTokenDomain.consume(new ConsumeTokenReq(accountId, amount, action, remark));
    }

    @Override
    public void grant(Long accountId, Long amount, String remark) {
        if (accountId == null || amount == null || amount <= 0) {
            return;
        }
        aiTokenDomain.purchase(new PurchaseTokenReq(accountId, amount));
    }
}
