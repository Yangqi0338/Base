package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 账号默认门店查询入参
 *
 * @author KC
 */
@Data
public class DefaultStoreRpcQuery implements Serializable {

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 按账号ID构造
     *
     * @param accountId 账号ID
     * @return 查询入参
     */
    public static DefaultStoreRpcQuery of(Long accountId) {
        DefaultStoreRpcQuery query = new DefaultStoreRpcQuery();
        query.setAccountId(accountId);
        return query;
    }
}
