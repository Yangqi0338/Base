package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.domain.adapt.api.StoreAccountApi;
import com.newzkl.platform.base.biz.store.facade.StoreAccountFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountPaySaveReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * 门店客户出站端口实现
 *
 * <p>经门店域 {@link StoreAccountFacade}(基础层实现) 通告会员支付事件。Base 单体现态下 facade 实现与本类同上下文,
 * 直接按接口注入; 拆服务时改为远程 consumer, 端口签名不变</p>
 *
 * @author KC
 */
@Component("orderStoreAccountApi")
public class StoreAccountApiImpl implements StoreAccountApi {

    @RpcReference
    private StoreAccountFacade storeAccountFacade;

    @Override
    public void storeAccountPay(Long storeId, Long accountId, Money payAmount) {
        StoreAccountPaySaveReq req = new StoreAccountPaySaveReq();
        req.setStoreId(storeId);
        req.setAccountId(accountId);
        req.setPayAmount(payAmount);
        storeAccountFacade.storeAccountPayEvent(req);
    }
}
