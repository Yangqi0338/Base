package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 门店客户关系批量查询入参
 */
@Data
public class StoreAccountBatchRpcQuery implements Serializable {

    /**
     * 会员账号ID列表
     */
    private List<Long> accountIdList;

    /**
     * 按会员账号ID列表构造
     *
     * @param accountIdList 会员账号ID列表
     * @return 查询入参
     */
    public static StoreAccountBatchRpcQuery of(List<Long> accountIdList) {
        StoreAccountBatchRpcQuery query = new StoreAccountBatchRpcQuery();
        query.setAccountIdList(accountIdList);
        return query;
    }
}
