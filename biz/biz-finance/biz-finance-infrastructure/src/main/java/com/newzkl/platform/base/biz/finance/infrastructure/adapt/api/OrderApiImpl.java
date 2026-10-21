package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.OrderApi;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderChannelPayRpcReq;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderIdRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderMemberPayRpcReq;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderNoRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class OrderApiImpl implements OrderApi {

    @RpcReference
    private OrderFacade orderFacade;

    @Override
    public void orderChannelPay(AccountEnum.Identity identity, String orderNo) {
        orderFacade.orderChannelPay(OrderChannelPayRpcReq.of(identity, orderNo));
    }

    @Override
    public boolean orderMemberPay(Long orderId) {
        Map<Long, String> orderNoMap = orderFacade.getOrderNo(OrderIdRpcQuery.of(List.of(orderId)));
        return orderFacade.orderMemberPay(OrderMemberPayRpcReq.of(CollUtil.newArrayList(orderNoMap.values())));
    }

    @Override
    public Long orderChannelId(Long orderId) {
        return orderFacade.getOrderChannelId(OrderIdRpcQuery.of(List.of(orderId))).get(orderId);
    }

    @Override
    public Long orderIdByOrderNo(AccountEnum.Identity identity, String orderNo) {
        return orderFacade.getOrderId(OrderNoRpcQuery.of(List.of(orderNo))).get(orderNo);
    }
}
