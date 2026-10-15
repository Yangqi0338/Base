package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.WxOpenIdRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.PayFacade;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.store.model.req.StoreOrderPayRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.facade.PayBaseResult;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * {@code ChannelApi} 默认兜底实现
 *
 * <p>TODO[cross-service]: 渠道域(user)跨域链延迟, 入口 starter 侧远程 consumer 覆盖。</p>
 *
 * @author KC
 */
@Component("storePayApi")
public class PayApiImpl implements PayApi {

    @RpcReference
    private PayFacade payFacade;
    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public StoreOrderPayRes orderPay(OrderPayReq orderPayReq) {
        String wxOpenId = accountFacade.queryWxOpenId(WxOpenIdRpcQuery.of(orderPayReq.getAccountId(), orderPayReq.getIdentity()));
        orderPayReq.setWxOpenId(wxOpenId);

        PayBaseResult payBaseResult = payFacade.orderPay(orderPayReq);
        return TransferUtils.transfer(payBaseResult, StoreOrderPayRes.class);
    }
}
