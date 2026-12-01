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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会订货 500/700 关闭回调测试
 *
 * <p>关闭委托应用服务, 已完成订单拒绝, 已关闭订单幂等</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("会订货 500/700 关闭回调")
class OrderFacadeHdhCallbackCloseTest {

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
    @DisplayName("500 已退款: 委托关闭并返回成功")
    void refundShouldCloseOrder() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_RECEIVE));
        when(orderService.thirdPartyCloseOrder(ORDER_NO)).thenReturn(true);

        boolean handled = facade().handleStatusCallback(request(500, "已退款"));

        assertTrue(handled);
        verify(orderService).thirdPartyCloseOrder(ORDER_NO);
    }

    @Test
    @DisplayName("700 已关闭: 委托关闭并返回成功")
    void closedStatusShouldCloseOrder() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_DELIVER));
        when(orderService.thirdPartyCloseOrder(ORDER_NO)).thenReturn(true);

        boolean handled = facade().handleStatusCallback(request(700, "已关闭"));

        assertTrue(handled);
        verify(orderService).thirdPartyCloseOrder(ORDER_NO);
    }

    @Test
    @DisplayName("已关闭订单: 幂等成功, 不重复关闭")
    void alreadyClosedShouldReturnTrue() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.CLOSE));

        boolean handled = facade().handleStatusCallback(request(700, "已关闭"));

        assertTrue(handled);
        verify(orderService, never()).thirdPartyCloseOrder(ORDER_NO);
    }

    @Test
    @DisplayName("已完成订单: 关闭被拒绝")
    void successOrderShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.SUCCESS));
        when(orderService.thirdPartyCloseOrder(ORDER_NO)).thenReturn(false);

        boolean handled = facade().handleStatusCallback(request(500, "已退款"));

        assertFalse(handled);
    }

    private OrderCallbackRequest request(int code, String status) {
        OrderCallbackRequest request = new OrderCallbackRequest();
        request.setOrderNum(HDH_ORDER_NO);
        request.setUserOrderNum(ORDER_NO);
        request.setOrderStatusCode(code);
        request.setOrderStatus(status);
        request.setPkgList(List.of(pkg(code, status)));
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
