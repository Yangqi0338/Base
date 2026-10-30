package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.freight.FreightDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 订单整单聚合测试
 *
 * <p>订单不存在时应抛业务异常, 不能把 NPE 传播到 facade 调用方</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单整单聚合")
class OrderDomainImplOrderAggTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private SupplierApi supplierApi;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private PayApi balancePayApi;
    @Mock
    private FreightDomain freightDomain;
    @Mock
    private SettleDomain settleDomain;

    @Test
    @DisplayName("订单不存在抛业务异常")
    void orderAggVO_shouldThrowWhenOrderMissing() {
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(null);
        OrderDomainImpl domain = new OrderDomainImpl(orderRepository, null, channelApi, supplierApi, localMessageApi,
                goodsApi, balancePayApi, freightDomain, settleDomain);

        assertThrows(BusinessException.class, () -> domain.orderAggVO(new OrderQuery()));
    }
}
