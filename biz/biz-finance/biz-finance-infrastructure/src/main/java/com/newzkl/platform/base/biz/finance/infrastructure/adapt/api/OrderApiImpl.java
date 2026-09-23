package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.OrderApi;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class OrderApiImpl implements OrderApi {

    @Autowired
    private OrderFacade orderFacade;

    @Override
    public void orderChannelPay(AccountEnum.Identity identity, String orderNo) {
        orderFacade.orderChannelPay(identity, orderNo);
    }

    @Override
    public Long orderMemberPay(Long orderId) {
        Map<Long, String> orderNoMap = orderFacade.getOrderNo(List.of(orderId));
        orderFacade.orderMemberPay(CollUtil.newArrayList(orderNoMap.values()));
        return orderFacade.getOrderChannelId(List.of(orderId)).get(orderId);
    }

    @Override
    public Long orderIdByOrderNo(AccountEnum.Identity identity, String orderNo) {
        return orderFacade.getOrderId(List.of(orderNo)).get(orderNo);
    }
}
