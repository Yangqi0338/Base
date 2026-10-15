package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 样板店商品复制上架入参
 *
 * @author KC
 */
@Data
public class ModelShopSyncRpcReq implements Serializable {

    /**
     * 样板店所属渠道商账号ID
     */
    private Long modelShopChannelId;

    /**
     * 目标渠道商账号ID
     */
    private Long channelId;

    /**
     * 商品ID集合
     *
     * @ext 内部会再过滤目标已有铺货
     */
    private List<Long> goodsIdList;

    /**
     * 按样板店渠道商、目标渠道商与商品ID集合构造
     *
     * @param modelShopChannelId 样板店所属渠道商账号ID
     * @param channelId 目标渠道商账号ID
     * @param goodsIdList 商品ID集合
     * @return 请求入参
     */
    public static ModelShopSyncRpcReq of(Long modelShopChannelId, Long channelId, List<Long> goodsIdList) {
        ModelShopSyncRpcReq req = new ModelShopSyncRpcReq();
        req.setModelShopChannelId(modelShopChannelId);
        req.setChannelId(channelId);
        req.setGoodsIdList(goodsIdList);
        return req;
    }
}
