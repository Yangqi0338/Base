package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商已铺货商品ID查询入参
 *
 * @author KC
 */
@Data
public class DistributedGoodsRpcQuery implements Serializable {

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 按渠道商ID构造
     *
     * @param channelId 渠道商ID
     * @return 查询入参
     */
    public static DistributedGoodsRpcQuery of(Long channelId) {
        DistributedGoodsRpcQuery query = new DistributedGoodsRpcQuery();
        query.setChannelId(channelId);
        return query;
    }
}
