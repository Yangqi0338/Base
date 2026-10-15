package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 按门店ID查门店入参
 *
 * @author KC
 */
@Data
public class StoreRpcQuery implements Serializable {

    /**
     * 门店ID
     *
     * @ext 为空返回 null
     */
    private Long storeId;

    /**
     * 按门店ID构造
     *
     * @param storeId 门店ID
     * @return 查询入参
     */
    public static StoreRpcQuery of(Long storeId) {
        StoreRpcQuery query = new StoreRpcQuery();
        query.setStoreId(storeId);
        return query;
    }
}
