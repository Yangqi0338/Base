package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.WxShippingApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.config.WxShippingProperties;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.vo.DeliverItemVO;
import com.newzkl.platform.base.biz.order.model.vo.DeliverVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderSkuInfo;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrder;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrderQuery;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingResult;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingUploadReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 微信发货上报编排测试(规则表 R1~R17)
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("微信发货上报编排")
class WxShippingDomainImplTest {

    private static final String ORDER_NO = "O202612020000000001";
    private static final Long MEMBER_ID = 7001L;
    private static final String OPENID = "o-test-openid";
    private static final String TX_ID = "4200000000202612020000000001";
    private static final LocalDateTime PAY_TIME = LocalDateTime.of(2026, 12, 2, 10, 0);
    private static final long PAY_CENT = 12900L;

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private AccountApi accountApi;
    @Mock
    private WxShippingApi wxShippingApi;

    @InjectMocks
    private WxShippingDomainImpl domain;

    private boolean enabledBackup;

    @BeforeEach
    void setUp() {
        enabledBackup = WxShippingProperties.enabled;
        WxShippingProperties.enabled = true;
        when(accountApi.queryWxOpenId(MEMBER_ID)).thenReturn(OPENID);
        when(orderRepository.order(any())).thenReturn(order(OrderEnum.OrderType.MEMBER, PaymentEnum.PayType.WX));
        when(orderRepository.skuOrderListByOrderNos(List.of(ORDER_NO))).thenReturn(List.of(
                sku(11L, "洗发水", "500ml"), sku(12L, "沐浴露", null)));
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(List.of(deliver("YD100", "韵达快递", 11L, 2)));
        givenWxOrders(1, List.of(paid(TX_ID, PAY_CENT)));
        when(wxShippingApi.upload(any())).thenReturn(WxShippingResult.SUCCESS);
    }

    @AfterEach
    void tearDown() {
        WxShippingProperties.enabled = enabledBackup;
    }

    @Test
    @DisplayName("R1 开关关闭: 不调任何 port")
    void disabledShouldSkip() {
        WxShippingProperties.enabled = false;
        domain.upload(ORDER_NO, false);
        verifyNoInteractions(orderRepository, accountApi, wxShippingApi);
    }

    @Test
    @DisplayName("R3 非 C 端或非小程序支付: 不调微信")
    void nonMemberOrNonWxShouldSkip() {
        when(orderRepository.order(any())).thenReturn(order(OrderEnum.OrderType.CHANNEL, PaymentEnum.PayType.WX));
        domain.upload(ORDER_NO, false);
        when(orderRepository.order(any())).thenReturn(order(OrderEnum.OrderType.MEMBER, PaymentEnum.PayType.WX_WEB));
        domain.upload(ORDER_NO, false);
        verifyNoInteractions(wxShippingApi, accountApi);
    }

    @Test
    @DisplayName("R4 openid 为空: 转人工不上报")
    void blankOpenidShouldManual() {
        when(accountApi.queryWxOpenId(MEMBER_ID)).thenReturn(null);
        domain.upload(ORDER_NO, false);
        verify(wxShippingApi, never()).upload(any());
    }

    @Test
    @DisplayName("R5/R6/R12/R14 单包裹: 统一发货, 按待发货反查, 商品描述含规格与数量")
    void singlePackageShouldUnifiedDelivery() {
        domain.upload(ORDER_NO, false);

        ArgumentCaptor<WxPaidOrderQuery> q = ArgumentCaptor.forClass(WxPaidOrderQuery.class);
        verify(wxShippingApi).listPaidOrders(q.capture());
        assertEquals(1, q.getValue().getOrderState());
        assertEquals(OPENID, q.getValue().getOpenid());
        assertEquals(PAY_TIME.minusMinutes(WxShippingProperties.payTimeWindowMinutes), q.getValue().getPayTimeBegin());
        assertEquals(PAY_TIME.plusMinutes(WxShippingProperties.payTimeWindowMinutes), q.getValue().getPayTimeEnd());

        WxShippingUploadReq req = captureUpload();
        assertEquals(TX_ID, req.getTransactionId());
        assertEquals(OPENID, req.getOpenid());
        assertEquals(1, req.getDeliveryMode());
        assertNull(req.getAllDelivered());
        assertEquals(1, req.getPackages().size());
        assertEquals("YD100", req.getPackages().get(0).getTrackingNo());
        assertEquals("YD", req.getPackages().get(0).getExpressCompany());
        assertEquals("洗发水 500ml*2", req.getPackages().get(0).getItemDesc());
        assertNull(req.getPackages().get(0).getReceiverContact());
    }

    @Test
    @DisplayName("R13 多包裹: 分拆发货且全部发完")
    void multiPackageShouldSplitDelivery() {
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(List.of(
                deliver("YD100", "韵达快递", 11L, 2), deliver("YD200", "韵达快递", 12L, 1)));
        domain.upload(ORDER_NO, false);

        WxShippingUploadReq req = captureUpload();
        assertEquals(2, req.getDeliveryMode());
        assertEquals(Boolean.TRUE, req.getAllDelivered());
        assertEquals("沐浴露*1", req.getPackages().get(1).getItemDesc());
    }

    @Test
    @DisplayName("R6 金额不符的候选被过滤")
    void amountMismatchShouldBeFiltered() {
        givenWxOrders(1, List.of(paid("other", 100L), paid(TX_ID, PAY_CENT)));
        domain.upload(ORDER_NO, false);
        assertEquals(TX_ID, captureUpload().getTransactionId());
    }

    @Test
    @DisplayName("R7 待发货查无但已发货有: 视为已上报, 不再调录入")
    void alreadyShippedShouldSkip() {
        givenWxOrders(1, List.of());
        givenWxOrders(2, List.of(paid(TX_ID, PAY_CENT)));
        domain.upload(ORDER_NO, false);
        verify(wxShippingApi, never()).upload(any());
    }

    @Test
    @DisplayName("R5 resend: 直接按已发货反查并录入")
    void resendShouldQueryShipped() {
        givenWxOrders(1, List.of());
        givenWxOrders(2, List.of(paid(TX_ID, PAY_CENT)));
        domain.upload(ORDER_NO, true);
        assertEquals(TX_ID, captureUpload().getTransactionId());
    }

    @Test
    @DisplayName("R8 匹配多单: 转人工")
    void ambiguousMatchShouldManual() {
        givenWxOrders(1, List.of(paid("a", PAY_CENT), paid("b", PAY_CENT)));
        domain.upload(ORDER_NO, false);
        verify(wxShippingApi, never()).upload(any());
    }

    @Test
    @DisplayName("R9/R10 无发货单或超 15 包裹: 转人工")
    void packageCountOutOfRangeShouldManual() {
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(List.of());
        domain.upload(ORDER_NO, false);
        List<DeliverVO> many = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            many.add(deliver("YD" + i, "韵达快递", 11L, 1));
        }
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(many);
        domain.upload(ORDER_NO, false);
        verify(wxShippingApi, never()).upload(any());
    }

    @Test
    @DisplayName("R11 快递公司无运力映射: 转人工")
    void unmappedCompanyShouldManual() {
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(List.of(deliver("X1", "不存在的快递", 11L, 1)));
        domain.upload(ORDER_NO, false);
        verify(wxShippingApi, never()).upload(any());
    }

    @Test
    @DisplayName("R14 商品描述超 120 字截断")
    void longItemDescShouldBeTruncated() {
        when(orderRepository.skuOrderListByOrderNos(List.of(ORDER_NO))).thenReturn(List.of(sku(11L, "长".repeat(200), null)));
        domain.upload(ORDER_NO, false);
        String desc = captureUpload().getPackages().get(0).getItemDesc();
        assertEquals(120, desc.length());
        assertTrue(desc.endsWith("..."));
    }

    @Test
    @DisplayName("R15 顺丰: 带收件人手机号掩码")
    void shunfengShouldCarryMaskedContact() {
        when(orderRepository.deliverListByOrderNo(ORDER_NO)).thenReturn(List.of(deliver("SF100", "顺丰快运", 11L, 1)));
        domain.upload(ORDER_NO, false);
        WxShippingUploadReq.Package pkg = captureUpload().getPackages().get(0);
        assertEquals("SF", pkg.getExpressCompany());
        assertEquals("138****5678", pkg.getReceiverContact());
    }

    @Test
    @DisplayName("R17 port 抛异常: 原样上抛交 MQ 重试")
    void portExceptionShouldPropagate() {
        when(wxShippingApi.upload(any())).thenThrow(new IllegalStateException("network"));
        assertThrows(IllegalStateException.class, () -> domain.upload(ORDER_NO, false));
    }

    private WxShippingUploadReq captureUpload() {
        ArgumentCaptor<WxShippingUploadReq> c = ArgumentCaptor.forClass(WxShippingUploadReq.class);
        verify(wxShippingApi).upload(c.capture());
        return c.getValue();
    }

    private void givenWxOrders(int state, List<WxPaidOrder> list) {
        when(wxShippingApi.listPaidOrders(argThat(q -> q != null && q.getOrderState() == state))).thenReturn(list);
    }

    private static OrderDTO order(OrderEnum.OrderType type, PaymentEnum.PayType payType) {
        OrderDTO o = new OrderDTO();
        o.setOrderNo(ORDER_NO);
        o.setOrderType(type);
        o.setPayType(payType);
        o.setPayTime(PAY_TIME);
        o.setMemberId(MEMBER_ID);
        OrderAmountVO amount = new OrderAmountVO();
        amount.setPayAmount(Money.of(PAY_CENT));
        o.setAmount(amount);
        ShipVO ship = new ShipVO();
        ship.setShipPhone("13812345678");
        o.setShipVO(ship);
        return o;
    }

    private static SkuOrderDTO sku(Long skuId, String spuName, String saleAttribute) {
        SkuOrderDTO s = new SkuOrderDTO();
        s.setSkuId(skuId);
        OrderSpuInfo spu = new OrderSpuInfo();
        spu.setName(spuName);
        s.setSpuInfo(spu);
        OrderSkuInfo skuInfo = new OrderSkuInfo();
        skuInfo.setSaleAttribute(saleAttribute);
        s.setSkuInfo(skuInfo);
        return s;
    }

    private static DeliverVO deliver(String expressNo, String company, Long skuId, int count) {
        DeliverVO d = new DeliverVO();
        d.setOrderNo(ORDER_NO);
        d.setExpressNo(expressNo);
        d.setExpressCompanyName(company);
        DeliverItemVO item = new DeliverItemVO();
        item.setSkuId(skuId);
        item.setCount(count);
        d.setItem(List.of(item));
        return d;
    }

    private static WxPaidOrder paid(String txId, long cent) {
        WxPaidOrder p = new WxPaidOrder();
        p.setTransactionId(txId);
        p.setPaidAmount(cent);
        return p;
    }
}
