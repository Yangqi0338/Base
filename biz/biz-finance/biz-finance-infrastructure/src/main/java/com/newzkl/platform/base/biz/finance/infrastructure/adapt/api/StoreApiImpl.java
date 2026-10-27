package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.finance.model.pay.res.StoreOrderInfo;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * {@code StoreApi} 默认兜底实现
 *
 * @author KC
 */
@Component("financeStoreApi")
public class StoreApiImpl implements StoreApi {

    @RpcReference
    private StoreFacade storeFacade;

    @Override
    public boolean openStore(Long accountId, StoreOrderInfo storeInfo) {
        StoreRegisterReq storeRegisterReq = new StoreRegisterReq();
        storeRegisterReq.setChannelId(accountId);
        storeRegisterReq.setStoreType(storeInfo.getStoreType());
        storeRegisterReq.setStoreName(storeInfo.getStoreName());
        storeRegisterReq.setAddress(storeInfo.getAddress());
        storeRegisterReq.setContactName(storeInfo.getContactName());
        storeRegisterReq.setContactPhone(storeInfo.getContactPhone());
        return storeFacade.openStore(storeRegisterReq);
    }
}
