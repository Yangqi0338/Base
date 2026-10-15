package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店已发布样式编码更新入参
 *
 * @author KC
 */
@Data
public class StoreStyleCodeRpcReq implements Serializable {

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 样式编码
     */
    private String styleCode;

    /**
     * 按门店ID与样式编码构造
     *
     * @param storeId 门店ID
     * @param styleCode 样式编码
     * @return 请求入参
     */
    public static StoreStyleCodeRpcReq of(Long storeId, String styleCode) {
        StoreStyleCodeRpcReq req = new StoreStyleCodeRpcReq();
        req.setStoreId(storeId);
        req.setStyleCode(styleCode);
        return req;
    }
}
