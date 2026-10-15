package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道商商品集合入参
 *
 * @author KC
 */
@Data
public class ChannelGoodsRpcQuery implements Serializable {

    /**
     * 目标渠道商账号ID
     */
    private Long channelId;

    /**
     * 商品ID集合
     */
    private List<Long> goodsIdList;

    /**
     * 按渠道商与商品ID集合构造
     *
     * @param channelId 目标渠道商账号ID
     * @param goodsIdList 商品ID集合
     * @return 查询入参
     */
    public static ChannelGoodsRpcQuery of(Long channelId, List<Long> goodsIdList) {
        ChannelGoodsRpcQuery query = new ChannelGoodsRpcQuery();
        query.setChannelId(channelId);
        query.setGoodsIdList(goodsIdList);
        return query;
    }
}
