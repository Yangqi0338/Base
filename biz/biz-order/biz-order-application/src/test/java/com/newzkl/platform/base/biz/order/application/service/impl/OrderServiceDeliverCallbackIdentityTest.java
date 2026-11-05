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
import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.res.DeliverRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 回调发货状态记录操作人测试
 *
 * <p>三方回调没有登录态, 发货状态记录必须回退平台身份, 不能写空角色</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("回调发货状态记录操作人")
class OrderServiceDeliverCallbackIdentityTest {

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
    @DisplayName("无登录态: 状态记录使用平台身份")
    void deliverWithoutLoginShouldUsePlatformIdentity() {
        DeliverRes deliverRes = new DeliverRes();
        OrderVO orderVO = new OrderVO();
        orderVO.setOrderNo("O1");
        orderVO.setOrderState(OrderEnum.State.WAIT_DELIVER);
        deliverRes.setOrderVO(orderVO);
        when(orderDomain.deliverCreate(any(DeliverCommand.class))).thenReturn(deliverRes);
        when(orderRepository.skuOrderListByOrderNos(anyList())).thenReturn(Collections.emptyList());

        DeliverCommand command = new DeliverCommand();
        command.setOrderNo("O1");
        command.setExpressCompanyName("韵达快递");
        command.setExpressNo("EX-1");
        orderService.deliverCreate(command);

        verify(localMessageApi).sendOrderNewRecordEvent(anyList(), eq(OrderEnum.State.WAIT_DELIVER),
                eq(OrderEnum.State.WAIT_RECEIVE), eq(AccountEnum.Identity.PLATFORM.getCode()),
                eq(AccountEnum.Identity.PLATFORM));
    }
}
