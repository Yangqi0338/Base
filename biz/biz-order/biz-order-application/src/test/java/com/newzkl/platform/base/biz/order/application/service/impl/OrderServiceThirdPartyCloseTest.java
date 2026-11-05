package com.newzkl.platform.base.biz.order.application.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.StoreAccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 三方关闭订单应用服务测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("三方关闭订单应用服务")
class OrderServiceThirdPartyCloseTest {

    @Mock
    private OrderDomain orderDomain;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RefundRepository refundRepository;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private PayApi payApi;
    @Mock
    private SettleDomain settleDomain;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private SupplierApi supplierApi;
    @Mock
    private StoreAccountApi storeAccountApi;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    @DisplayName("委托领域关闭并返回结果")
    void shouldDelegateToDomain() {
        when(orderDomain.thirdPartyCloseOrder("O1")).thenReturn(true);

        assertTrue(orderService.thirdPartyCloseOrder("O1"));
        verify(orderDomain).thirdPartyCloseOrder("O1");
    }

    @Test
    @DisplayName("领域拒绝关闭时返回 false")
    void shouldReturnDomainResult() {
        when(orderDomain.thirdPartyCloseOrder("O1")).thenReturn(false);

        assertFalse(orderService.thirdPartyCloseOrder("O1"));
    }
}
