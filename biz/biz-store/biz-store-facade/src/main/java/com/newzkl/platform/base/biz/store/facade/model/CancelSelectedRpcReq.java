package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商取消选品入参
 *
 * @author KC
 */
@Data
public class CancelSelectedRpcReq implements Serializable {

    /**
     * 商品ID
     */
    private Long goodsId;

    /**
     * 渠道商ID
     */
    private Long channelId;

    /**
     * 按商品ID与渠道商ID构造
     *
     * @param goodsId 商品ID
     * @param channelId 渠道商ID
     * @return 请求入参
     */
    public static CancelSelectedRpcReq of(Long goodsId, Long channelId) {
        CancelSelectedRpcReq req = new CancelSelectedRpcReq();
        req.setGoodsId(goodsId);
        req.setChannelId(channelId);
        return req;
    }
}
