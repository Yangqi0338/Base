package com.newzkl.platform.base.biz.store.facade;


import com.newzkl.platform.base.biz.store.facade.model.StoreAccountSaveReq;

/**
 * 门店用户关系facade
 */
public interface StoreAccountFacade {

    /**
     * 创建门店用户关系
     *
     * @param req 请求参数
     */
    void createStoreAccount(StoreAccountSaveReq req);
}
