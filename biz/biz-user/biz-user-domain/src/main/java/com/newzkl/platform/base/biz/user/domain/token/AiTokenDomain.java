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
     * 购买 Token（充值）
     */
    AiTokenAccountVO purchase(PurchaseTokenReq req);

    /**
     * 消耗 Token
     *
     * @throws InsufficientTokenException 余额不足
     */
    AiTokenAccountVO consume(ConsumeTokenReq req);

    /**
     * 检查余额是否充足
     */
    boolean hasEnough(Long accountId, Long amount);
}
