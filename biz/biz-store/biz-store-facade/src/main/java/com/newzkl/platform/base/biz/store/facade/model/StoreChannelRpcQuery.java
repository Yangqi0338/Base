package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 按渠道商查门店入参
 *
 * @author KC
 */
@Data
public class StoreChannelRpcQuery implements Serializable {

    /**
     * 渠道商ID
     *
     * @ext 为空返回 null
     */
    private Long channelId;

    /**
     * 按渠道商ID构造
     *
     * @param channelId 渠道商ID
     * @return 查询入参
     */
    public static StoreChannelRpcQuery of(Long channelId) {
        StoreChannelRpcQuery query = new StoreChannelRpcQuery();
        query.setChannelId(channelId);
        return query;
    }
}
