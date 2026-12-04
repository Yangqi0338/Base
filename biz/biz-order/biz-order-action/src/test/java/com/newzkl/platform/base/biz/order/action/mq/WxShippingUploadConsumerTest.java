package com.newzkl.platform.base.biz.order.action.mq;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.WxShippingApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.event.OrderWxShippingUploadEvent;
import com.newzkl.platform.base.biz.order.model.vo.DeliverItemVO;
import com.newzkl.platform.base.biz.order.model.vo.DeliverVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderSkuInfo;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrder;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingUploadReq;
import com.newzkl.platform.base.common.core.logistics.LogisticsMethod;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.wechat.WxEnum;
import com.newzkl.platform.base.common.core.wechat.WxMethod;
import com.newzkl.platform.base.common.core.wechat.WxProperties;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link WxShippingUploadConsumer} 行为测试
 *
 * <p>覆盖开关跳过、非目标订单类型跳过、openid 缺失、单号匹配失败、包裹超限、
 * 快递映射缺失、顺丰缺手机号、微信录入失败（转人工）和正常上报成功。</p>
 *
 * <p>静态依赖隔离策略：</p>
 * <ul>
 *   <li>{@link WxProperties} — 直接写静态字段，测后 {@link AfterEach} 还原。</li>
 *   <li>{@link LogisticsMethod} — {@link MockedStatic}，精确控制映射结果。</li>
 * </ul>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("WxShippingUploadConsumer 行为测试")
class WxShippingUploadConsumerTest {

    private static final String ORDER_NO = "ORD-20261204-001";
    private static final String OPENID  = "oABC123";
    private static final String TX_ID   = "TX4200001001";
    private static final long   PAY_CENT = 29900L;

    @Mock private OrderRepository orderRepository;
    @Mock private AccountApi accountApi;
    @Mock private WxShippingApi wxShippingApi;

    private WxShippingUploadConsumer consumer;

    // ─── 还原静态字段 ──────────────────────────────────────────────────────────

    private boolean origEnabled;
    private int     origWindowMinutes;
    private String  origSfDeliveryId;
    private String  origDefaultItemName;

    @BeforeEach
    void setUp() {
        consumer = new WxShippingUploadConsumer(orderRepository, accountApi, wxShippingApi);

        // 快照
        origEnabled         = WxProperties.shippingEnabled;
        origWindowMinutes   = WxProperties.payTimeWindowMinutes;
        origSfDeliveryId    = WxProperties.sfDeliveryId;
        origDefaultItemName = WxProperties.defaultItemName;

        // 大多数用例：开关开启
        WxProperties.shippingEnabled       = true;
        WxProperties.payTimeWindowMinutes  = 30;
        WxProperties.sfDeliveryId          = "SF";
        WxProperties.defaultItemName       = "商品";
    }

    @AfterEach
    void tearDown() {
        WxProperties.shippingEnabled      = origEnabled;
        WxProperties.payTimeWindowMinutes = origWindowMinutes;
        WxProperties.sfDeliveryId         = origSfDeliveryId;
        WxProperties.defaultItemName      = origDefaultItemName;
    }

    // ─── 1. 开关关闭 ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("shippingEnabled=false → 直接跳过，不查订单")
    void skipWhenDisabled() {
        WxProperties.shippingEnabled = false;

        remoteProcess(ORDER_NO, false);

        verify(orderRepository, never()).order(any());
    }

    // ─── 2. 订单不存在 ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("订单不存在 → 转人工（不抛异常）")
    void manualWhenOrderNotFound() {
        when(orderRepository.order(any())).thenReturn(null);

        remoteProcess(ORDER_NO, false);

        verify(wxShippingApi, never()).upload(any());
    }

    // ─── 3. 查询仅限目标订单类型 ───────────────────────────────────────────────

    @Test
    @DisplayName("查询携带 MEMBER + WX 过滤条件；无匹配时不继续处理")
    void queryUsesMemberAndWxFilter() {
        // 模拟 DB 对 MEMBER+WX 过滤后无匹配（非目标订单类型/支付方式在 repository 层被过滤）
        when(orderRepository.order(any())).thenReturn(null);

        remoteProcess(ORDER_NO, false);

        ArgumentCaptor<OrderQuery> captor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderRepository).order(captor.capture());
        assertEquals(OrderEnum.OrderType.MEMBER, captor.getValue().getOrderType());
        verify(accountApi, never()).queryWxOpenId(anyLong());
    }

    // ─── 4. openid 为空 ───────────────────────────────────────────────────────

    @Test
    @DisplayName("openid 为空 → 转人工")
    void manualWhenOpenidBlank() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn("");

        remoteProcess(ORDER_NO, false);

        verify(wxShippingApi, never()).upload(any());
    }

    // ─── 5. 微信单号匹配失败（首次发货路径）─────────────────────────────────

    @Test
    @DisplayName("待发货列表为空且已发货列表也为空 → 转人工 hits=0")
    void manualWhenNoMatchInToShip() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(Collections.emptyList());

        remoteProcess(ORDER_NO, false);

        verify(wxShippingApi, never()).upload(any());
    }

    @Test
    @DisplayName("待发货列表多匹配 → 转人工 hits=N")
    void manualWhenMultipleToShipMatches() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(
                List.of(paidOrder(TX_ID, PAY_CENT), paidOrder("TX_OTHER", PAY_CENT)));

        remoteProcess(ORDER_NO, false);

        verify(wxShippingApi, never()).upload(any());
    }

    @Test
    @DisplayName("待发货 0 但已发货精确 1 匹配 → 视为已上报，静默返回")
    void skipWhenAlreadyShipped() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        // 首次查 TO_SHIP → 空；再查 SHIPPED → 1 条
        when(wxShippingApi.listPaidOrders(any()))
                .thenReturn(Collections.emptyList())
                .thenReturn(List.of(paidOrder(TX_ID, PAY_CENT)));

        remoteProcess(ORDER_NO, false);

        verify(wxShippingApi, never()).upload(any());
    }

    // ─── 6. 重发路径单号匹配失败 ──────────────────────────────────────────────

    @Test
    @DisplayName("resend=true 时已发货列表无匹配 → 转人工")
    void manualWhenResendNoMatch() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(Collections.emptyList());

        remoteProcess(ORDER_NO, true);

        verify(wxShippingApi, never()).upload(any());
    }

    // ─── 7. 无发货单 ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("发货单列表为空 → 转人工")
    void manualWhenNoDelivers() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(List.of(paidOrder(TX_ID, PAY_CENT)));
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(Collections.emptyList());

        remoteProcess(ORDER_NO, false);

        verify(wxShippingApi, never()).upload(any());
    }

    // ─── 8. 包裹数超限 ────────────────────────────────────────────────────────

    @Test
    @DisplayName("包裹数超 MAX_SHIPPING_PACKAGES=15 → 转人工")
    void manualWhenTooManyPackages() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(List.of(paidOrder(TX_ID, PAY_CENT)));
        // 16 条发货单（超过 WxMethod.MAX_SHIPPING_PACKAGES = 15）
        when(orderRepository.deliverListByOrderNo(ORDER_NO))
                .thenReturn(deliveries(WxMethod.MAX_SHIPPING_PACKAGES + 1, "YD", "YD"));

        remoteProcess(ORDER_NO, false);

        verify(wxShippingApi, never()).upload(any());
    }

    // ─── 9. 快递公司无微信映射 ────────────────────────────────────────────────

    @Test
    @DisplayName("快递公司无微信运力映射 → 转人工")
    void manualWhenNoWxMapping() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(List.of(paidOrder(TX_ID, PAY_CENT)));
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(deliveries(1, "未知快递", null));
        when(orderRepository.skuOrderListByOrderNos(any())).thenReturn(Collections.emptyList());

        try (MockedStatic<LogisticsMethod> lm = mockStatic(LogisticsMethod.class)) {
            lm.when(() -> LogisticsMethod.wxDeliveryId("未知快递")).thenReturn(null);

            remoteProcess(ORDER_NO, false);
        }

        verify(wxShippingApi, never()).upload(any());
    }

    // ─── 10. 顺丰缺收件人手机号 ───────────────────────────────────────────────

    @Test
    @DisplayName("顺丰包裹缺收件人手机号 → 转人工")
    void manualWhenSfMissingPhone() {
        OrderDTO order = wxMemberOrder();
        order.setShipVO(null);           // 无收件人手机号
        when(orderRepository.order(any())).thenReturn(order);
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(List.of(paidOrder(TX_ID, PAY_CENT)));
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(deliveries(1, "顺丰速运", "SF"));
        when(orderRepository.skuOrderListByOrderNos(any())).thenReturn(Collections.emptyList());

        try (MockedStatic<LogisticsMethod> lm = mockStatic(LogisticsMethod.class)) {
            lm.when(() -> LogisticsMethod.wxDeliveryId("顺丰速运")).thenReturn("SF");

            remoteProcess(ORDER_NO, false);
        }

        verify(wxShippingApi, never()).upload(any());
    }

    // ─── 11. 微信录入失败（转人工） ──────────────────────────────────────────

    @Test
    @DisplayName("wxShippingApi.upload 返回 MANUAL → 记录人工处理，不抛异常")
    void manualWhenUploadReturnManual() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(List.of(paidOrder(TX_ID, PAY_CENT)));
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(deliveries(1, "圆通速递", "YT"));
        when(orderRepository.skuOrderListByOrderNos(any())).thenReturn(Collections.emptyList());
        when(wxShippingApi.upload(any())).thenReturn(WxEnum.ShippingResult.MANUAL);

        try (MockedStatic<LogisticsMethod> lm = mockStatic(LogisticsMethod.class)) {
            lm.when(() -> LogisticsMethod.wxDeliveryId("圆通速递")).thenReturn("YT");

            remoteProcess(ORDER_NO, false);
        }

        // upload 被调用，但不抛异常（转人工日志）
        verify(wxShippingApi).upload(any());
    }

    // ─── 12. 正常上报成功 ────────────────────────────────────────────────────

    @Test
    @DisplayName("单包裹统一发货成功：delivery_mode=UNIFIED，upload 收到正确 req")
    void successUnifiedShipment() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(List.of(paidOrder(TX_ID, PAY_CENT)));
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(deliveries(1, "圆通速递", "YT"));
        when(orderRepository.skuOrderListByOrderNos(any())).thenReturn(List.of(skuOrder(1L, "洗发水", null)));
        when(wxShippingApi.upload(any())).thenReturn(WxEnum.ShippingResult.SUCCESS);

        try (MockedStatic<LogisticsMethod> lm = mockStatic(LogisticsMethod.class)) {
            lm.when(() -> LogisticsMethod.wxDeliveryId("圆通速递")).thenReturn("YT");

            remoteProcess(ORDER_NO, false);
        }

        ArgumentCaptor<WxShippingUploadReq> captor = ArgumentCaptor.forClass(WxShippingUploadReq.class);
        verify(wxShippingApi).upload(captor.capture());
        WxShippingUploadReq req = captor.getValue();
        assertEquals(TX_ID,  req.getTransactionId());
        assertEquals(OPENID, req.getOpenid());
        assertEquals(WxEnum.DeliveryMode.UNIFIED.getCode(), req.getDeliveryMode());
        assertNull(req.getAllDelivered());
        assertEquals(1, req.getPackages().size());
        assertEquals("YT1",     req.getPackages().get(0).getTrackingNo());
        assertEquals("YT",       req.getPackages().get(0).getExpressCompany());
    }

    @Test
    @DisplayName("多包裹分拆发货成功：delivery_mode=SPLIT，allDelivered=true")
    void successSplitShipment() {
        when(orderRepository.order(any())).thenReturn(wxMemberOrder());
        when(accountApi.queryWxOpenId(anyLong())).thenReturn(OPENID);
        when(wxShippingApi.listPaidOrders(any())).thenReturn(List.of(paidOrder(TX_ID, PAY_CENT)));
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(deliveries(2, "圆通速递", "YT"));
        when(orderRepository.skuOrderListByOrderNos(any())).thenReturn(Collections.emptyList());
        when(wxShippingApi.upload(any())).thenReturn(WxEnum.ShippingResult.SUCCESS);

        try (MockedStatic<LogisticsMethod> lm = mockStatic(LogisticsMethod.class)) {
            lm.when(() -> LogisticsMethod.wxDeliveryId("圆通速递")).thenReturn("YT");

            remoteProcess(ORDER_NO, false);
        }

        ArgumentCaptor<WxShippingUploadReq> captor = ArgumentCaptor.forClass(WxShippingUploadReq.class);
        verify(wxShippingApi).upload(captor.capture());
        WxShippingUploadReq req = captor.getValue();
        assertEquals(WxEnum.DeliveryMode.SPLIT.getCode(), req.getDeliveryMode());
        assertEquals(Boolean.TRUE, req.getAllDelivered());
        assertEquals(2, req.getPackages().size());
    }

    // ─── 辅助构造 ─────────────────────────────────────────────────────────────

    private void remoteProcess(String orderNo, boolean resend) {
        OrderWxShippingUploadEvent event = new OrderWxShippingUploadEvent();
        event.setOrderNo(orderNo);
        event.setResend(resend);
        consumer.remoteProcess(event, Map.of());
    }

    private static OrderDTO wxMemberOrder() {
        return order(OrderEnum.OrderType.MEMBER, PaymentEnum.PayType.WX);
    }

    private static OrderDTO order(OrderEnum.OrderType type, PaymentEnum.PayType payType) {
        OrderDTO o = new OrderDTO();
        o.setOrderNo(ORDER_NO);
        o.setMemberId(100L);
        o.setOrderType(type);
        o.setPayType(payType);
        o.setPayTime(LocalDateTime.of(2026, 12, 4, 10, 0));

        OrderAmountVO amount = new OrderAmountVO();
        amount.setPayAmount(Money.of(PAY_CENT));
        o.setAmount(amount);

        ShipVO ship = new ShipVO();
        ship.setShipPhone("13800138000");
        o.setShipVO(ship);

        return o;
    }

    private static WxPaidOrder paidOrder(String txId, long paidCent) {
        WxPaidOrder p = new WxPaidOrder();
        p.setTransactionId(txId);
        p.setPaidAmount(paidCent);
        p.setOrderState(WxEnum.OrderState.TO_SHIP.getCode());
        return p;
    }

    private static List<DeliverVO> deliveries(int count, String company, String expressNoPrefix) {
        return java.util.stream.IntStream.rangeClosed(1, count).mapToObj(i -> {
            DeliverVO d = new DeliverVO();
            d.setExpressCompanyName(company);
            d.setExpressNo(expressNoPrefix == null ? "NO" + i : expressNoPrefix + i);
            DeliverItemVO item = new DeliverItemVO();
            item.setSkuId((long) i);
            item.setCount(1);
            d.setItem(List.of(item));
            return d;
        }).toList();
    }

    private static SkuOrderDTO skuOrder(Long skuId, String spuName, String saleAttr) {
        SkuOrderDTO s = new SkuOrderDTO();
        s.setSkuId(skuId);
        OrderSpuInfo spu = new OrderSpuInfo();
        spu.setName(spuName);
        s.setSpuInfo(spu);
        if (saleAttr != null) {
            OrderSkuInfo sku = new OrderSkuInfo();
            sku.setSaleAttribute(saleAttr);
            s.setSkuInfo(sku);
        }
        return s;
    }
}
