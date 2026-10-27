package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

/**
 * 商品位出站端口
 *
 * @author KC
 */
public interface GoodsSeatApi {

    /**
     * 扣减渠道商商品位
     *
     * @param channelId     渠道商账号ID
     * @param num           扣减数量
     * @param joinRecordKey 关联业务键
     */
    void subChannelGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey);

    /**
     * 返还渠道商商品位
     *
     * @param channelId     渠道商账号ID
     * @param num           返还数量
     * @param joinRecordKey 关联业务键
     */
    void addChannelGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey);

    /**
     * 查询渠道商商品位账户余额
     *
     * @param channelId 渠道商账号ID
     * @return 席位快照
     */
    GoodsSeatBalanceInfo queryChannelGoodsSeat(Long channelId);
}
