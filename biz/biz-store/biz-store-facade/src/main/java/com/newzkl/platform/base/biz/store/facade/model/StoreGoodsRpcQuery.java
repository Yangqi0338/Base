package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 按铺货记录查商品ID入参
 *
 * @author KC
 */
@Data
public class StoreGoodsRpcQuery implements Serializable {

    /**
     * 铺货记录ID
     */
    private Long id;

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 按铺货记录ID与渠道商ID构造
     *
     * @param id 铺货记录ID
     * @param channelId 渠道商ID
     * @return 查询入参
     */
    public static StoreGoodsRpcQuery of(Long id, Long channelId) {
        StoreGoodsRpcQuery query = new StoreGoodsRpcQuery();
        query.setId(id);
        query.setChannelId(channelId);
        return query;
    }
}
