package com.newzkl.platform.base.biz.account.domain.adapt.api;

/**
 * 门店用户关系
 */
public interface StoreAccountApi {
    /** 显式来源绑定失败时回滚注册 */
    void bindOnRegistration(StoreAccountCreateReq req);

    /**
     * 创建门店用户关系
     *
     * @param req 请求参数
     */
    void createStoreAccount(StoreAccountCreateReq req);
}
