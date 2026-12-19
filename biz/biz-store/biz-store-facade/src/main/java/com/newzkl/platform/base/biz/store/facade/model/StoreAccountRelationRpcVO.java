package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 会员关联门店 RPC 出参
 */
@Data
public class StoreAccountRelationRpcVO implements Serializable {

    /**
     * 会员账号ID
     */
    private Long accountId;

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 门店名称
     */
    private String storeName;
}
