package com.newzkl.platform.base.biz.account.domain.adapt.api;

/**
 * 门店用户关系
 */
public interface StoreAccountApi {
    /**
     * 创建门店用户关系
     *
     * @param req 请求参数
     */
    void createStoreAccount(StoreAccountCreateReq req);
}
