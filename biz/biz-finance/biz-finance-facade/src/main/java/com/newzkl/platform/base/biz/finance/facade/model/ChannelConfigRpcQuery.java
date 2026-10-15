package com.newzkl.platform.base.biz.finance.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商服务费配置查询入参
 *
 * <p>跨域调用方按渠道商查询其服务费配置</p>
 *
 * @author KC
 */
@Data
public class ChannelConfigRpcQuery implements Serializable {

    /**
     * 渠道商账号ID
     */
    private Long channelId;

    /**
     * 按渠道商构造查询入参
     *
     * @param channelId 渠道商账号ID
     * @return 渠道商服务费配置查询入参
     */
    public static ChannelConfigRpcQuery of(Long channelId) {
        ChannelConfigRpcQuery query = new ChannelConfigRpcQuery();
        query.setChannelId(channelId);
        return query;
    }
}
