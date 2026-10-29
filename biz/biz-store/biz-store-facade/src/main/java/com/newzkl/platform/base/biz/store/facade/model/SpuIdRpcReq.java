package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 单商品请求
 *
 * @author KC
 */
@Data
public class SpuIdRpcReq implements Serializable {

    /**
     * 商品主键
     */
    private Long spuId;

    /**
     * 按商品主键构造
     *
     * @param spuId 商品主键
     * @return 请求对象
     */
    public static SpuIdRpcReq of(Long spuId) {
        SpuIdRpcReq req = new SpuIdRpcReq();
        req.setSpuId(spuId);
        return req;
    }
}
