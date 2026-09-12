package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;

@Data
public class StoreAccountSaveReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 门店id
     */
    private Long storeId;

    /**
     * 客户id
     */
    private Long accountId;
}
