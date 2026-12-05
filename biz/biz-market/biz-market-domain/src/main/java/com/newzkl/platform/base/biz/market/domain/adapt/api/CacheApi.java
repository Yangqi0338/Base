package com.newzkl.platform.base.biz.market.domain.adapt.api;

/**
 * 缓存
 *
 * @author KC
 */
public interface CacheApi {

    /**
     * 校验账号核销未被冻结
     *
     * @param accountId 账号ID
     */
    void checkRedemptionCodeNotFrozen(Long accountId);

    /**
     * 记录一次兑换码不存在，达到阈值时冻结并抛出提示
     *
     * @param accountId 账号ID
     */
    void recordRedemptionCodeFailure(Long accountId);

    /**
     * 核销成功后清零失败计数
     *
     * @param accountId 账号ID
     */
    void redemptionCodeClear(Long accountId);
}
