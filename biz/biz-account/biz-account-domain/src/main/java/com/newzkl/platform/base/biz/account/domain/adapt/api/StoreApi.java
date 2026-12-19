package com.newzkl.platform.base.biz.account.domain.adapt.api;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

/**
 * 门店
 */
public interface StoreApi {

    /**
     * 开通门店
     *
     * @param accountId 渠道商ID
     * @param storeType 门店类型
     * @param storeName 门店名称
     * @param address   门店地址
     * @return 是否成功
     */
    boolean openStore(Long accountId, Long storeType, String storeName, String address);

    /**
     * 查渠道商数字门店基础信息
     *
     * @param channelId 渠道商ID
     * @return 门店名称 + LOGO, 未开店返回 null
     */
    StoreBriefVO storeBriefByChannelId(Long channelId);

    /**
     * 按会员账号批量查询默认关联门店
     *
     * @param accountIdList 会员账号ID列表
     * @return 会员账号ID -> 默认门店基础信息, 无关联不落键
     */
    Map<Long, StoreBriefVO> storeBriefByAccountIds(List<Long> accountIdList);

    boolean edit(Long id, Long storeType, String storeName, String storeAddress);
}
