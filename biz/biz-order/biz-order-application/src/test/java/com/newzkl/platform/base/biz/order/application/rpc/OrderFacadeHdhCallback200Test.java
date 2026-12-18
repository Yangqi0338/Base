package com.newzkl.platform.base.biz.order.application.rpc;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
import com.newzkl.platform.base.biz.order.model.req.DeliverItemCommand;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会订货 200 待收货回调测试
 *
 * <p>回调 skuId 是外部 SKU, 发货必须复用正常发货服务; 映射失败不得静默成功</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("会订货 200 待收货回调")
class OrderFacadeHdhCallback200Test {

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
    @DisplayName("足量发货: 按外部SKU映射并走 OrderService.deliverCreate")
    void fullPackageShouldDeliverThroughOrderService() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_DELIVER, skuOrder("SKU-1", 100L, 1)));
        when(goodsApi.querySkuIdListByOutId(List.of("OUT-1"))).thenReturn(List.of(apiSku(100L, "OUT-1")));
        when(queryService.skuOrderVOList(any(SkuOrderQuery.class)))
                .thenReturn(page(skuOrder("SKU-1", 100L, 1)));

        boolean handled = facade().handleStatusCallback(request(200, "待收货", pkg(200, "EX-1", item("OUT-1", 1))));

        assertTrue(handled);
        ArgumentCaptor<DeliverCommand> captor = ArgumentCaptor.forClass(DeliverCommand.class);
        verify(orderService).deliverCreate(captor.capture());
        DeliverCommand command = captor.getValue();
        assertEquals(ORDER_NO, command.getOrderNo());
        assertEquals("韵达快递", command.getExpressCompanyName());
        assertEquals("EX-1", command.getExpressNo());
        assertEquals(1, command.getDeliverItemCommandList().size());
        DeliverItemCommand item = command.getDeliverItemCommandList().get(0);
        assertEquals(100L, item.getSkuId());
        assertEquals(1, item.getCount());
    }

    @Test
    @DisplayName("部分数量发货: 发货数量取回调数量")
    void partialPackageShouldDeliverCallbackCount() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_DELIVER, skuOrder("SKU-1", 100L, 3)));
        when(goodsApi.querySkuIdListByOutId(List.of("OUT-1"))).thenReturn(List.of(apiSku(100L, "OUT-1")));
        when(queryService.skuOrderVOList(any(SkuOrderQuery.class)))
                .thenReturn(page(skuOrder("SKU-1", 100L, 3)));

        boolean handled = facade().handleStatusCallback(request(200, "待收货", pkg(200, "EX-1", item("OUT-1", 1))));

        assertTrue(handled);
        ArgumentCaptor<DeliverCommand> captor = ArgumentCaptor.forClass(DeliverCommand.class);
        verify(orderService).deliverCreate(captor.capture());
        assertEquals(1, captor.getValue().getDeliverItemCommandList().get(0).getCount());
    }

    @Test
    @DisplayName("多包裹: 每个包裹各发一次")
    void multiPackageShouldDeliverEachPackage() {
        when(orderDomain.orderAggVO(ORDER_NO))
                .thenReturn(order(OrderEnum.State.WAIT_DELIVER,
                        skuOrder("SKU-1", 100L, 1), skuOrder("SKU-2", 101L, 1)));
        when(goodsApi.querySkuIdListByOutId(List.of("OUT-1", "OUT-2")))
                .thenReturn(List.of(apiSku(100L, "OUT-1"), apiSku(101L, "OUT-2")));
        when(queryService.skuOrderVOList(any(SkuOrderQuery.class)))
                .thenReturn(page(skuOrder("SKU-1", 100L, 1), skuOrder("SKU-2", 101L, 1)));

        boolean handled = facade().handleStatusCallback(request(200, "待收货",
                pkg(200, "EX-1", item("OUT-1", 1)),
                pkg(200, "EX-2", item("OUT-2", 1))));

        assertTrue(handled);
        ArgumentCaptor<DeliverCommand> captor = ArgumentCaptor.forClass(DeliverCommand.class);
        verify(orderService, times(2)).deliverCreate(captor.capture());
        assertEquals("EX-1", captor.getAllValues().get(0).getExpressNo());
        assertEquals("EX-2", captor.getAllValues().get(1).getExpressNo());
    }

    @Test
    @DisplayName("外部SKU未映射: 返回 false, 不发货")
    void unknownOutSkuShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_DELIVER, skuOrder("SKU-1", 100L, 1)));
        when(goodsApi.querySkuIdListByOutId(anyList())).thenReturn(List.of());

        boolean handled = facade().handleStatusCallback(request(200, "待收货", pkg(200, "EX-1", item("OUT-X", 1))));

        assertFalse(handled);
        verify(orderService, never()).deliverCreate(any(DeliverCommand.class));
    }

    @Test
    @DisplayName("已待收货重复回调: 幂等成功, 不重复发货")
    void duplicateWaitReceiveShouldReturnTrue() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_RECEIVE, skuOrder("SKU-1", 100L, 1)));

        boolean handled = facade().handleStatusCallback(request(200, "待收货", pkg(200, "EX-1", item("OUT-1", 1))));

        assertTrue(handled);
        verify(orderService, never()).deliverCreate(any(DeliverCommand.class));
    }

    @Test
    @DisplayName("发货服务异常: 异常向上抛出, 由事务回滚")
    void deliveryFailureShouldPropagate() {
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(order(OrderEnum.State.WAIT_DELIVER, skuOrder("SKU-1", 100L, 1)));
        when(goodsApi.querySkuIdListByOutId(List.of("OUT-1"))).thenReturn(List.of(apiSku(100L, "OUT-1")));
        when(queryService.skuOrderVOList(any(SkuOrderQuery.class)))
                .thenReturn(page(skuOrder("SKU-1", 100L, 1)));
        doThrow(new IllegalStateException("超发")).when(orderService).deliverCreate(any(DeliverCommand.class));

        assertThrows(IllegalStateException.class,
                () -> facade().handleStatusCallback(request(200, "待收货", pkg(200, "EX-1", item("OUT-1", 2)))));
    }

    private OrderCallbackRequest request(int code, String status, PkgInfo... pkgs) {
        OrderCallbackRequest request = new OrderCallbackRequest();
        request.setOrderNum(HDH_ORDER_NO);
        request.setUserOrderNum(ORDER_NO);
        request.setOrderStatusCode(code);
        request.setOrderStatus(status);
        request.setPkgList(List.of(pkgs));
        return request;
    }

    private PkgInfo pkg(int code, String expressNo, ItemInfo... items) {
        PkgInfo pkg = new PkgInfo();
        pkg.setPkgNo("PKG-" + expressNo);
        pkg.setOrderStatusCode(code);
        pkg.setOrderStatus(code == 200 ? "待收货" : "已收货");
        pkg.setExpressCompany("韵达快递");
        pkg.setExpressNum(expressNo);
        pkg.setItemList(List.of(items));
        return pkg;
    }

    private ItemInfo item(String outSkuId, int number) {
        ItemInfo item = new ItemInfo();
        item.setChannelName("国内发货");
        item.setChannelType("2");
        item.setItemId("ITEM-1");
        item.setSkuId(outSkuId);
        item.setItemCode("CODE-1");
        item.setNumber(number);
        return item;
    }

    private OrderRes order(OrderEnum.State state, SkuOrderVO... skus) {
        OrderRes order = new OrderRes();
        order.setId(1L);
        order.setOrderNo(ORDER_NO);
        order.setOrderState(state);
        order.setSkuOrderList(List.of(skus));
        return order;
    }

    private SkuOrderVO skuOrder(String skuOrderNo, Long skuId, int count) {
        SkuOrderVO sku = new SkuOrderVO();
        sku.setSkuOrderNo(skuOrderNo);
        sku.setSkuId(skuId);
        sku.setOrderNo(ORDER_NO);
        sku.setOrderState(OrderEnum.State.WAIT_DELIVER);
        sku.setCount(count);
        sku.setDeliverCount(0);
        return sku;
    }

    private ApiSkuVO apiSku(Long id, String outSkuId) {
        ApiSkuVO sku = new ApiSkuVO();
        sku.setId(id);
        sku.setOutSkuId(outSkuId);
        return sku;
    }

    private Page<SkuOrderVO> page(SkuOrderVO... skus) {
        Page<SkuOrderVO> page = new Page<>();
        page.setRecords(List.of(skus));
        return page;
    }
}
