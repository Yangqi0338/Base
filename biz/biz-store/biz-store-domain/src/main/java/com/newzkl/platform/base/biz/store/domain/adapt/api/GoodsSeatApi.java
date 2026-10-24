package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

/**
 * 商品位出站端口(biz-store → biz-finance)
 *
 * <p>按 biz 间调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 以 {@code @RpcReference} 调对端 {@code GoodsSeatFacade},
 * 单体 ↔ 微服务可切换。</p>
 *
 * <p>用途: 铺货上下架联动商品位 —— 上架扣 1 位、下架返 1 位。
 * {@code joinRecordKey} 取铺货行主键({@code storeGoodsId}), 扣位与返位按同一业务键对账。</p>
 *
 * @author KC
 */
public interface GoodsSeatApi {

    /**
     * 扣减渠道商商品位
     *
     * <p>额度不足由 finance 侧抛 PARAM「剩余商品位不足，请充值」, 调用方同事务整体回滚</p>
     *
     * @param channelId     渠道商账号ID
     * @param num           扣减数量
     * @param joinRecordKey 关联业务键(铺货行主键 storeGoodsId)
     */
    void subChannelGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey);

    /**
     * 返还渠道商商品位
     *
     * <p>与 {@link #subChannelGoodsSeat} 成对, 记一条商品下架返还商品位变动;
     * 返还无额度上限校验</p>
     *
     * @param channelId     渠道商账号ID
     * @param num           返还数量
     * @param joinRecordKey 关联业务键(铺货行主键 storeGoodsId)
     */
    void addChannelGoodsSeat(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey);

    /**
     * 查询渠道商商品位账户余额
     *
     * <p>口径与 {@code /seatPackage/seatPackageStoreVO} 一致: 总数取累计入账
     * {@code total_amount}, 剩余取当前余额 {@code amount}; 1 分 = 1 席</p>
     *
     * @param channelId 渠道商账号ID
     * @return 席位快照, 账户缺失或入参为空时总/剩余均为 0
     */
    GoodsSeatBalanceInfo queryChannelGoodsSeat(Long channelId);
}
