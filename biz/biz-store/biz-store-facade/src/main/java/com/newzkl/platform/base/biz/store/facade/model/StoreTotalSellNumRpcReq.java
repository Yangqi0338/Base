package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店累计总销量回写入参
 *
 * @author KC
 */
@Data
public class StoreTotalSellNumRpcReq implements Serializable {

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 汇总总销量
     */
    private Long totalSellNum;

    /**
     * 按门店ID与汇总总销量构造
     *
     * @param storeId      门店ID
     * @param totalSellNum 汇总总销量
     * @return 请求入参
     */
    public static StoreTotalSellNumRpcReq of(Long storeId, Long totalSellNum) {
        StoreTotalSellNumRpcReq req = new StoreTotalSellNumRpcReq();
        req.setStoreId(storeId);
        req.setTotalSellNum(totalSellNum);
        return req;
    }
}
