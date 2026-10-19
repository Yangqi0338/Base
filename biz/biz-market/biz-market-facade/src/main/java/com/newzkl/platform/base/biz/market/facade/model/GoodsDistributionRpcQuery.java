package com.newzkl.platform.base.biz.market.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商铺货商品查询入参
 */
@Data
public class GoodsDistributionRpcQuery implements Serializable {

    /**
     * 渠道商账号ID
     */
    @NotNull
    private Long channelId;

    /**
     * SPU主键
     */
    @NotNull
    private Long spuId;

    /**
     * 按渠道商和SPU主键构造
     *
     * @param channelId 渠道商账号ID
     * @param spuId SPU主键
     * @return 查询入参
     */
    public static GoodsDistributionRpcQuery of(Long channelId, Long spuId) {
        GoodsDistributionRpcQuery query = new GoodsDistributionRpcQuery();
        query.setChannelId(channelId);
        query.setSpuId(spuId);
        return query;
    }
}
