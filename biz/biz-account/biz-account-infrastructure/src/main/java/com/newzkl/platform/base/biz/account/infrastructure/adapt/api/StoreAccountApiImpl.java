package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreAccountApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreAccountCreateReq;
import com.newzkl.platform.base.biz.store.facade.StoreAccountFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountSaveReq;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

@Component("storeApi")
public class StoreAccountApiImpl implements StoreAccountApi {
    @RpcReference
    private StoreAccountFacade storeAccountFacade;

    @Override
    public void bindOnRegistration(StoreAccountCreateReq req) {
        storeAccountFacade.bindOnRegistration(TransferUtils.transfer(req, StoreAccountSaveReq.class));
    }

    /**
     * 创建门店用户关系
     *
     * @param req 请求参数
     */
    @Override
    public void createStoreAccount(StoreAccountCreateReq req) {
        storeAccountFacade.createStoreAccount(TransferUtils.transfer(req, StoreAccountSaveReq.class));
    }
}
