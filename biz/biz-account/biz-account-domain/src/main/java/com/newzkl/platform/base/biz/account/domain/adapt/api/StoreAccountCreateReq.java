package com.newzkl.platform.base.biz.account.domain.adapt.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 门店账号关联入参
 *
 * @author KC
 */
@Data
public class StoreAccountCreateReq implements Serializable {

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 账户ID
     */
    private Long accountId;

    /**
     * 是否默认门店
     */
    private Integer isDefault;
}
