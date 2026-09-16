package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Service;

@Service("accountStoreApi")
public class StoreApiImpl implements StoreApi {

    @RpcReference
    private StoreFacade storeFacade;

    @Override
    public boolean openStore(Long accountId, Long storeType, String storeName, String address) {
        StoreRegisterReq req = new StoreRegisterReq();
        req.setChannelId(accountId);
        req.setStoreType(storeType);
        req.setStoreName(storeName);
        req.setAddress(address);
        return storeFacade.openStore(req);
    }
}
