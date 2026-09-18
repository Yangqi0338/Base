package com.newzkl.platform.base.biz.user.domain.token;

import com.newzkl.platform.base.biz.user.model.token.AiTokenAccountVO;
import com.newzkl.platform.base.biz.user.model.token.req.ConsumeTokenReq;
import com.newzkl.platform.base.biz.user.model.token.req.PurchaseTokenReq;

/**
 * AI Token 资产 Domain
 *
 * @author KC
 */
public interface AiTokenDomain {

    /**
     * 查询 Token 余额
     */
    AiTokenAccountVO getBalance(Long accountId);

    /**
     * 查询 Token 余额（无账户返回空，不抛异常，供 facade 层使用）
     */
    java.util.Optional<AiTokenAccountVO> getBalanceOrEmpty(Long accountId);

    /**
     * 购买 Token（充值/发放）
     */
    AiTokenAccountVO purchase(PurchaseTokenReq req);

    /**
     * 消耗 Token（事后扣费；允许透支成负数，超额部分平台承担，负余额打 WARN）
     *
     * @throws InsufficientTokenException 账户不存在
     */
    AiTokenAccountVO consume(ConsumeTokenReq req);

    /**
     * 检查余额是否充足（预检门槛用 amount=1，即「余额 > 0 才放行」）
     */
    boolean hasEnough(Long accountId, Long amount);
}
