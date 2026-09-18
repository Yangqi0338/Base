package com.newzkl.platform.base.biz.ai.domain.adapt.api;

/**
 * AI Token 资产端口（biz-ai → biz-user 跨 biz 调用，实现走 @RpcReference AiTokenFacade）
 *
 * <p>计费口径：预检门槛 = 余额 > 0；事后按实际 token 扣减，允许透支（平台承担）。</p>
 *
 * @author KC
 */
public interface AiTokenApi {

    /**
     * 查询剩余 Token（无账户/未登录返回 0）
     */
    Long getRemaining(Long accountId);

    /**
     * 预检：是否有权发起 AI 调用（余额 > 0）
     */
    boolean hasEnough(Long accountId);

    /**
     * 事后扣减（允许透支）
     *
     * @param action 动作（CHAT / EMBEDDING / IMAGE / VIDEO）
     * @param remark 备注（建议带 agentType + sessionId）
     */
    void consume(Long accountId, Long amount, String action, String remark);
}
