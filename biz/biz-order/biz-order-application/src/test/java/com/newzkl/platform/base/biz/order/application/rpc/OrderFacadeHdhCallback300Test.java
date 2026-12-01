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
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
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
 * 会订货 300 已收货回调测试
 *
 * <p>只收回调覆盖且仍待收货的 SKU, 复用正常收货服务, 重复回调幂等</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("会订货 300 已收货回调")
class OrderFacadeHdhCallback300Test {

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
    @DisplayName("部分收货: 只收回调覆盖的待收货 SKU")
    void partialReceiveShouldOnlyReceiveCallbackSkus() {
        when(orderDomain.orderAggVO(ORDER_NO))
                .thenReturn(order(OrderEnum.State.WAIT_RECEIVE, skuOrder("SKU-1", 100L, OrderEnum.State.WAIT_RECEIVE)));
        when(goodsApi.querySkuIdListByOutId(List.of("OUT-1"))).thenReturn(List.of(apiSku(100L, "OUT-1")));
        when(queryService.skuOrderVOList(any(SkuOrderQuery.class)))
                .thenReturn(page(skuOrder("SKU-1", 100L, OrderEnum.State.WAIT_RECEIVE)));

        boolean handled = facade().handleStatusCallback(request(300, "已收货", pkg(item("OUT-1", 1))));

        assertTrue(handled);
        verify(orderService).receiveSkuOrder(ORDER_NO, List.of("SKU-1"));
    }

    @Test
    @DisplayName("全部收货: 传入全部待收货 SKU 订单号")
    void fullReceiveShouldReceiveAllCallbackSkus() {
        when(orderDomain.orderAggVO(ORDER_NO))
                .thenReturn(order(OrderEnum.State.WAIT_RECEIVE,
                        skuOrder("SKU-1", 100L, OrderEnum.State.WAIT_RECEIVE),
                        skuOrder("SKU-2", 101L, OrderEnum.State.WAIT_RECEIVE)));
        when(goodsApi.querySkuIdListByOutId(List.of("OUT-1", "OUT-2")))
                .thenReturn(List.of(apiSku(100L, "OUT-1"), apiSku(101L, "OUT-2")));
        when(queryService.skuOrderVOList(any(SkuOrderQuery.class)))
                .thenReturn(page(skuOrder("SKU-1", 100L, OrderEnum.State.WAIT_RECEIVE),
                        skuOrder("SKU-2", 101L, OrderEnum.State.WAIT_RECEIVE)));

        boolean handled = facade().handleStatusCallback(request(300, "已收货",
                pkg(item("OUT-1", 1), item("OUT-2", 1))));

        assertTrue(handled);
        verify(orderService).receiveSkuOrder(ORDER_NO, List.of("SKU-1", "SKU-2"));
    }

    @Test
    @DisplayName("重复收货: SKU 均已收货时幂等成功")
    void duplicateReceiveShouldReturnTrue() {
        when(orderDomain.orderAggVO(ORDER_NO))
                .thenReturn(order(OrderEnum.State.WAIT_RECEIVE,
                        skuOrder("SKU-1", 100L, OrderEnum.State.DOWN_RECEIVE)));
        when(goodsApi.querySkuIdListByOutId(List.of("OUT-1"))).thenReturn(List.of(apiSku(100L, "OUT-1")));
        when(queryService.skuOrderVOList(any(SkuOrderQuery.class)))
                .thenReturn(page(skuOrder("SKU-1", 100L, OrderEnum.State.DOWN_RECEIVE)));

        boolean handled = facade().handleStatusCallback(request(300, "已收货", pkg(item("OUT-1", 1))));

        assertTrue(handled);
        verify(orderService, never()).receiveSkuOrder(any(), anyList());
    }

    @Test
    @DisplayName("外部SKU未映射: 返回 false, 不收货")
    void unknownOutSkuShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO))
                .thenReturn(order(OrderEnum.State.WAIT_RECEIVE, skuOrder("SKU-1", 100L, OrderEnum.State.WAIT_RECEIVE)));
        when(goodsApi.querySkuIdListByOutId(anyList())).thenReturn(List.of());

        boolean handled = facade().handleStatusCallback(request(300, "已收货", pkg(item("OUT-X", 1))));

        assertFalse(handled);
        verify(orderService, never()).receiveSkuOrder(any(), anyList());
    }

    @Test
    @DisplayName("回调SKU不属于订单: 返回 false")
    void skuNotInOrderShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO))
                .thenReturn(order(OrderEnum.State.WAIT_RECEIVE, skuOrder("SKU-1", 100L, OrderEnum.State.WAIT_RECEIVE)));
        when(goodsApi.querySkuIdListByOutId(List.of("OUT-9"))).thenReturn(List.of(apiSku(999L, "OUT-9")));
        when(queryService.skuOrderVOList(any(SkuOrderQuery.class)))
                .thenReturn(page(skuOrder("SKU-1", 100L, OrderEnum.State.WAIT_RECEIVE)));

        boolean handled = facade().handleStatusCallback(request(300, "已收货", pkg(item("OUT-9", 1))));

        assertFalse(handled);
        verify(orderService, never()).receiveSkuOrder(any(), anyList());
    }

    @Test
    @DisplayName("待发货订单收到 300: 非法流转返回 false")
    void illegalStateShouldReturnFalse() {
        when(orderDomain.orderAggVO(ORDER_NO))
                .thenReturn(order(OrderEnum.State.WAIT_DELIVER, skuOrder("SKU-1", 100L, OrderEnum.State.WAIT_DELIVER)));

        boolean handled = facade().handleStatusCallback(request(300, "已收货", pkg(item("OUT-1", 1))));

        assertFalse(handled);
        verify(orderService, never()).receiveSkuOrder(any(), anyList());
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

    private PkgInfo pkg(ItemInfo... items) {
        PkgInfo pkg = new PkgInfo();
        pkg.setPkgNo("PKG-1");
        pkg.setOrderStatusCode(300);
        pkg.setOrderStatus("已收货");
        pkg.setExpressCompany("韵达快递");
        pkg.setExpressNum("EX-1");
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

    private SkuOrderVO skuOrder(String skuOrderNo, Long skuId, OrderEnum.State state) {
        SkuOrderVO sku = new SkuOrderVO();
        sku.setSkuOrderNo(skuOrderNo);
        sku.setSkuId(skuId);
        sku.setOrderNo(ORDER_NO);
        sku.setOrderState(state);
        sku.setCount(1);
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
