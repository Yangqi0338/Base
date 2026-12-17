package com.newzkl.platform.base.biz.store.domain.adapt.api;

import java.time.LocalDateTime;

/**
 * 门店事件出站端口
 */
public interface StoreEventApi {

    /**
     * 发布门店创建成功事件(BI 数字底座主体统计)
     *
     * @param storeId    新门店id(归属主体)
     * @param occurredAt 业务真实发生时间(门店创建时刻)
     */
    void opened(Long storeId, LocalDateTime occurredAt);

    /**
     * 发布渠道商选品事件(上链存证节点 GOODS_DISTRIBUTION 数据来源)
     *
     * <p>事务内调用时注册事务提交后投递, 回滚不投递; 非事务上下文直接投递</p>
     *
     * @param distributionId 铺货记录主键(商品级行, 即上链 bizNo)
     * @param channelId      渠道商账号(存证归属)
     * @param occurredAt     业务真实发生时间(选品落库时刻)
     */
    void goodsDistributed(Long distributionId, Long channelId, LocalDateTime occurredAt);
}
