package com.newzkl.platform.base.biz.user.domain.token;

import com.newzkl.platform.base.biz.user.domain.token.repository.AiTokenRepository;
import com.newzkl.platform.base.biz.user.model.token.AiTokenAccountVO;
import com.newzkl.platform.base.biz.user.model.token.req.ConsumeTokenReq;
import com.newzkl.platform.base.biz.user.model.token.req.PurchaseTokenReq;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI Token Domain 实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiTokenDomainImpl implements AiTokenDomain {

    private final AiTokenRepository tokenRepository;

    @Override
    public AiTokenAccountVO getBalance(Long accountId) {
        return tokenRepository.findByAccountId(accountId)
                .orElseThrow(() -> new InsufficientTokenException(accountId, 0L, 0L));
    }

    @Override
    public java.util.Optional<AiTokenAccountVO> getBalanceOrEmpty(Long accountId) {
        return tokenRepository.findByAccountId(accountId);
    }

    @Override
    public AiTokenAccountVO purchase(PurchaseTokenReq req) {
        tokenRepository.addAmount(req.accountId(), req.amount());
        tokenRepository.insertLog(req.accountId(), req.amount(), "PURCHASE", "充值/发放");
        log.info("Token 购买成功 accountId={} amount={}", req.accountId(), req.amount());
        return tokenRepository.findByAccountId(req.accountId()).orElseThrow();
    }

    @Override
    public AiTokenAccountVO consume(ConsumeTokenReq req) {
        var account = tokenRepository.findByAccountId(req.accountId())
                .orElseThrow(() -> new InsufficientTokenException(req.accountId(), req.amount(), 0L));

        // 事后扣费：允许透支成负数（超额平台承担），预检门槛在调用方（hasEnough）
        tokenRepository.subAmount(req.accountId(), req.amount());
        tokenRepository.insertLog(req.accountId(), req.amount(), req.action(), req.remark());

        long balanceAfter = account.remainingToken() - req.amount();
        if (balanceAfter < 0) {
            log.warn("Token 透支（平台承担）: accountId={} amount={} balanceAfter={}",
                    req.accountId(), req.amount(), balanceAfter);
        } else {
            log.info("Token 消耗成功 accountId={} amount={} balanceAfter={}",
                    req.accountId(), req.amount(), balanceAfter);
        }
        return tokenRepository.findByAccountId(req.accountId()).orElseThrow();
    }

    @Override
    public boolean hasEnough(Long accountId, Long amount) {
        return tokenRepository.findByAccountId(accountId)
                .map(a -> a.remainingToken() >= amount)
                .orElse(false);
    }
}
