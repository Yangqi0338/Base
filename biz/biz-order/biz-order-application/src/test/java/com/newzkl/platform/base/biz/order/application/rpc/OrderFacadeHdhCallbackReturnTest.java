package com.newzkl.platform.base.biz.order.application.rpc;

import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.facade.model.hdh.ItemInfo;
import com.newzkl.platform.base.biz.order.facade.model.hdh.OrderCallbackRequest;
import com.newzkl.platform.base.biz.order.facade.model.hdh.PkgInfo;
import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会订货回调返回语义测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("会订货回调返回语义")
class OrderFacadeHdhCallbackReturnTest {

    private static final String ORDER_NO = "O202610301804310001";
    private static final String HDH_ORDER_NO = "3640340917074011379";

    @Mock
    private OrderService orderService;
    @Mock
    private OrderDomain orderDomain;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private QueryService queryService;
    @Mock
    private CommitOrder commitOrder;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RefundRepository refundRepository;
    @Mock
    private SettleRepository settleRepository;

    private OrderFacadeImpl facade() {
        return new OrderFacadeImpl(orderService, orderDomain, localMessageApi, queryService, commitOrder,
                goodsApi, orderRepository, refundRepository, settleRepository, null);
    }

    @Test
    @DisplayName("待发货订单收到 100: 同状态幂等成功")
    void waitDeliverSameStateShouldReturnTrue() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_DELIVER));

        assertTrue(facade().handleStatusCallback(request(100, "待发货", 100)));
        verify(orderService, never()).deliverCreate(any(DeliverCommand.class));
    }

    @Test
    @DisplayName("待付款订单收到 1: 同状态幂等成功")
    void waitPaySameStateShouldReturnTrue() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.MEMBER_WAIT_PAY));

        assertTrue(facade().handleStatusCallback(request(1, "待付款", 1)));
    }

    @Test
    @DisplayName("待付款订单收到 100: 不跨付款节点推进")
    void waitDeliverOnWaitPayShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.MEMBER_WAIT_PAY));

        assertFalse(facade().handleStatusCallback(request(100, "待发货", 100)));
    }

    @Test
    @DisplayName("未映射状态码: 返回 false")
    void unmappedCodeShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_DELIVER));

        assertFalse(facade().handleStatusCallback(request(999, "未知状态", 999)));
    }

    @Test
    @DisplayName("订单不存在: 返回 false")
    void missingOrderShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(null);

        assertFalse(facade().handleStatusCallback(request(200, "待收货", 200)));
    }

    @Test
    @DisplayName("200 回调无待收货包裹: 不发货并返回 false")
    void waitReceiveWithoutMatchingPackageShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_DELIVER));

        assertFalse(facade().handleStatusCallback(request(200, "待收货", 300)));
        verify(orderService, never()).deliverCreate(any(DeliverCommand.class));
    }

    @Test
    @DisplayName("300 回调无已收货包裹: 不收货并返回 false")
    void downReceiveWithoutMatchingPackageShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_RECEIVE));

        assertFalse(facade().handleStatusCallback(request(300, "已收货", 200)));
        verify(orderService, never()).receiveSkuOrder(any(), anyList());
    }

    private OrderCallbackRequest request(int code, String status, int pkgStatusCode) {
        OrderCallbackRequest request = new OrderCallbackRequest();
        request.setOrderNum(HDH_ORDER_NO);
        request.setUserOrderNum(ORDER_NO);
        request.setOrderStatusCode(code);
        request.setOrderStatus(status);
        request.setPkgList(List.of(pkg(pkgStatusCode, status)));
        return request;
    }

    private PkgInfo pkg(int code, String status) {
        PkgInfo pkg = new PkgInfo();
        pkg.setPkgNo("PKG-1");
        pkg.setOrderStatusCode(code);
        pkg.setOrderStatus(status);
        pkg.setItemList(List.of(item()));
        return pkg;
    }

    private ItemInfo item() {
        ItemInfo item = new ItemInfo();
        item.setChannelName("国内发货");
        item.setChannelType("2");
        item.setItemId("ITEM-1");
        item.setSkuId("OUT-1");
        item.setItemCode("CODE-1");
        item.setNumber(1);
        return item;
    }

    private OrderRes order(OrderEnum.State state) {
        OrderRes order = new OrderRes();
        order.setId(1L);
        order.setOrderNo(ORDER_NO);
        order.setOrderState(state);
        order.setSkuOrderList(List.of(new SkuOrderVO()));
        return order;
    }
}
