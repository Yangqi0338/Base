package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 查渠道商基础信息入参
 *
 * @author KC
 */
@Data
public class ChannelBaseRpcQuery implements Serializable {

    /**
     * 渠道商ID
     *
     * @ext 与账号ID同值
     */
    private Long channelId;

    /**
     * 构造查渠道商基础信息入参
     *
     * @param channelId 渠道商ID
     * @return 查询入参
     */
    public static ChannelBaseRpcQuery of(Long channelId) {
        ChannelBaseRpcQuery query = new ChannelBaseRpcQuery();
        query.setChannelId(channelId);
        return query;
    }
}
