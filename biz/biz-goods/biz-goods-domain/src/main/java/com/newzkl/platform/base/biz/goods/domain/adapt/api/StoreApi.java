package com.newzkl.platform.base.biz.goods.domain.adapt.api;

/**
 * 门店出站口
 */
public interface StoreApi {

    /**
     * 获取账号的默认门店ID
     *
     * @param accountId 账号ID
     * @return 默认门店ID, 未绑定门店返回 null
     */
    Long defaultStoreId(Long accountId);
}
