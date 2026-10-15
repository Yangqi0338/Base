package com.newzkl.platform.base.biz.account.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 按账号ID查供应商入参
 *
 * @author KC
 */
@Data
public class SupplierIdRpcQuery implements Serializable {

    /**
     * 供应商账号ID
     */
    private Long accountId;

    /**
     * 构造按账号ID查供应商入参
     *
     * @param accountId 供应商账号ID
     * @return 查询入参
     */
    public static SupplierIdRpcQuery of(Long accountId) {
        SupplierIdRpcQuery query = new SupplierIdRpcQuery();
        query.setAccountId(accountId);
        return query;
    }
}
