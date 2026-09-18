package com.newzkl.platform.base.biz.user.facade;

/**
 * AI Token 资产 Facade（跨 biz 调用入口，biz-ai 消费）
 *
 * <p>计费口径：预检门槛 = 余额 > 0；事后按实际 token 扣减，允许透支（负余额平台承担）。</p>
 *
 * @author KC
 */
public interface AiTokenFacade {

    /**
     * 查询剩余 Token（无账户返回 0）
     */
    Long getRemaining(Long accountId);

    /**
     * 预检：余额是否大于 0（是否有权发起 AI 调用）
     */
    boolean hasEnough(Long accountId);

    /**
     * 事后扣减（允许透支成负数，平台承担超额部分）
     *
     * @param accountId 账号 ID
     * @param amount    消耗 token 数
     * @param action    动作（CHAT / EMBEDDING / IMAGE / VIDEO）
     * @param remark    备注（建议带 agentType + sessionId）
     */
    void consume(Long accountId, Long amount, String action, String remark);

    /**
     * 发放/充值 Token（运营发放或支付回调）
     */
    void grant(Long accountId, Long amount, String remark);
}
