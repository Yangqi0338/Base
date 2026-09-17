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
    public AiTokenAccountVO purchase(PurchaseTokenReq req) {
        tokenRepository.addAmount(req.accountId(), req.amount());
        log.info("Token 购买成功 accountId={} amount={}", req.accountId(), req.amount());
        return tokenRepository.findByAccountId(req.accountId()).orElseThrow();
    }

    @Override
    public AiTokenAccountVO consume(ConsumeTokenReq req) {
        var account = tokenRepository.findByAccountId(req.accountId())
                .orElseThrow(() -> new InsufficientTokenException(req.accountId(), req.amount(), 0L));

        if (account.remainingToken() < req.amount()) {
            throw new InsufficientTokenException(req.accountId(), req.amount(), account.remainingToken());
        }

        tokenRepository.subAmount(req.accountId(), req.amount());
        log.info("Token 消耗成功 accountId={} amount={}", req.accountId(), req.amount());
        return tokenRepository.findByAccountId(req.accountId()).orElseThrow();
    }

    @Override
    public boolean hasEnough(Long accountId, Long amount) {
        return tokenRepository.findByAccountId(accountId)
                .map(a -> a.remainingToken() >= amount)
                .orElse(false);
    }
}
