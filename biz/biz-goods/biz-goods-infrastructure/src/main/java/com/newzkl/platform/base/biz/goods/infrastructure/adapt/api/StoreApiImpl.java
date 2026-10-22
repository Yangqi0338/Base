package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.DefaultStoreRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Service;

/**
 * 门店出站口实现
 */
@Service("goodsStoreApi")
public class StoreApiImpl implements StoreApi {

    @RpcReference
    private StoreFacade storeFacade;

    /**
     * 获取账号的默认门店ID
     *
     * @param accountId 账号ID
     * @return 默认门店ID, 未绑定门店返回 null
     */
    @Override
    public Long defaultStoreId(Long accountId) {
        return storeFacade.defaultStoreId(DefaultStoreRpcQuery.of(accountId));
    }
}
