package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.GoodsStoreApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreAccountCreateReq;
import org.springframework.stereotype.Component;

/**
 * {@code GoodsStoreApi} 默认兜底实现
 *
 * @author KC
 */
@Component
public class GoodsStoreApiDefaultImpl implements GoodsStoreApi {

    @Override
    public void createStoreAccount(StoreAccountCreateReq req) {
        // TODO[cross-service]: 远程 goods 建立门店账号关联, 默认空实现
    }
}