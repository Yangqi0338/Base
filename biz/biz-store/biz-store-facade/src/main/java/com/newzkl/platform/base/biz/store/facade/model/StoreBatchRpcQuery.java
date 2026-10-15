package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 门店基础信息批量查询入参
 *
 * @author KC
 */
@Data
public class StoreBatchRpcQuery implements Serializable {

    /**
     * 门店ID列表
     */
    private List<Long> storeIdList;

    /**
     * 按门店ID列表构造
     *
     * @param storeIdList 门店ID列表
     * @return 查询入参
     */
    public static StoreBatchRpcQuery of(List<Long> storeIdList) {
        StoreBatchRpcQuery query = new StoreBatchRpcQuery();
        query.setStoreIdList(storeIdList);
        return query;
    }
}
