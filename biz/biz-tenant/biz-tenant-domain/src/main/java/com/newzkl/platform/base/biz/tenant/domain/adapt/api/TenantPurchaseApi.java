package com.newzkl.platform.base.biz.tenant.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;

import java.util.List;
import java.util.Map;

/**
 * 租户采购金钱包出站接口
 *
 * @author KC
 */
public interface TenantPurchaseApi {

    /**
     * 初始化租户渠道商的渠道采购金钱包
     *
     * @param channelId   渠道账号 ID
     * @param accountName 渠道账号名称
     */
    void initChannelPurchase(Long channelId, String accountName);

    /**
     * 批量获取渠道采购金当前余额
     *
     * @param channelIds 渠道账号 ID 列表
     * @return 渠道账号 ID 对应的余额
     */
    Map<Long, Money> queryChannelPurchaseBalances(List<Long> channelIds);

    /**
     * 按分发订单扣减渠道采购金
     *
     * @param channelId 渠道账号 ID
     * @param amount    扣减金额 (分)
     * @param orderNo   分发订单号
     */
    void deductChannelPurchase(Long channelId, Money amount, String orderNo);

    /**
     * 充值租户采购金
     *
     * @param accountId 钱包账户 ID
     * @param amount    充值金额
     */
    void rechargePurchase(Long accountId, Money amount);

    /**
     * 扣减租户采购金
     *
     * @param accountId 钱包账户 ID
     * @param amount    扣减金额
     * @param remark    操作备注
     */
    void deductPurchase(Long accountId, Money amount, String remark);
}
