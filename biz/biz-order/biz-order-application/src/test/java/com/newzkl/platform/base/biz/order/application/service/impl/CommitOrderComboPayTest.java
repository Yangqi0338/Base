package com.newzkl.platform.base.biz.order.application.service.impl;

import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.CciActivityApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.ShipAddressDomain;
import com.newzkl.platform.base.biz.order.model.dto.MemberComboBalanceDTO;
import com.newzkl.platform.base.biz.order.model.req.PayMemberOrderCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.BalancePayResult;
import com.newzkl.platform.base.common.ddd.facade.WxMiniPayResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 组合支付 (余额→CCI→汇付 优先级抵扣) 测试 (slug24 plans/07 口径变更)
 *
 * <p>服务端按优先级计算抵扣: 余额优先全扣, CCI 补差额, 剩余走三方;
 * 前端只选组合方式 (useBalance/useCci) 不传金额; 余额+CCI 覆盖全部应付时
 * 无三方支付, 对齐回调链路直接推进支付成功</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("组合支付优先级抵扣")
class CommitOrderComboPayTest {

    /** 订单号 */
    private static final String ORDER_NO = "O202611250000000010";
    /** 账号ID */
    private static final Long ACCOUNT_ID = 99L;

    @Mock
    private OrderDomain orderDomain;
    @Mock
    private OrderService orderService;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private PayApi orderPayApi;
    @Mock
    private QueryService queryService;
    @Mock
    private PurseApi accountPurseApi;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ShipAddressDomain shipAddressDomain;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private CciActivityApi cciActivityApi;

    @InjectMocks
    private CommitOrderImpl commitOrder;

    @Test
    @DisplayName("① 余额+CCI 覆盖全部应付: 全额抵扣, 不拉三方, 直接推进支付成功")
    void shouldAdvancePaidWhenComboCoversFullAmount() {
        givenOrder("50.00");
        givenBalances("30.00", "25.00");
        when(orderDomain.batchUpdateOrderState(anyList(), eq(OrderEnum.State.MEMBER_WAIT_PAY),
                eq(OrderEnum.State.CHANNEL_WAIT_PAY), any())).thenReturn(1);
        try (MockedStatic<SecurityUtils> ignored = mockSecurity()) {
            Object result = commitOrder.memberPayOrder(command(true, true));

            // 余额扣 30 (全扣), CCI 扣 20 (补差额), 合计覆盖 50
            assertDeducted(20.0, 30.0);
            verify(orderPayApi, never()).orderPay(any());
            // 对齐回调链路: 会员待付款→渠道商待付款 (支付成功)
            verify(orderDomain).batchUpdateOrderState(anyList(),
                    eq(OrderEnum.State.MEMBER_WAIT_PAY), eq(OrderEnum.State.CHANNEL_WAIT_PAY), eq(null));
            assertTrue(((BalancePayResult) result).isPayState());
        }
    }

    @Test
    @DisplayName("② 部分抵扣仍覆盖全部应付: 余额优先全扣, CCI 补差额, 无三方部分")
    void shouldCoverFullWhenBalanceInsufficientButCciEnough() {
        givenOrder("50.00");
        givenBalances("20.00", "40.00");
        try (MockedStatic<SecurityUtils> ignored = mockSecurity()) {
            commitOrder.memberPayOrder(command(true, true));

            // 余额扣 20 (全扣), CCI 扣 30 (补差额到 50)
            assertDeducted(30.0, 20.0);
            verify(orderPayApi, never()).orderPay(any());
        }
    }

    @Test
    @DisplayName("③ 抵扣不足仍走三方: 余额+CCI 扣完后差额拉汇付")
    void shouldPayDifferenceWhenComboInsufficient() {
        givenOrder("50.00");
        givenBalances("10.00", "15.00");
        when(orderPayApi.orderPay(any())).thenReturn(new WxMiniPayResult());
        try (MockedStatic<SecurityUtils> ignored = mockSecurity()) {
            commitOrder.memberPayOrder(command(true, true));

            verify(accountPurseApi).deductComboPay(eq(ORDER_NO), eq(ACCOUNT_ID), any(), any());
            // 三方部分 = 50 - 25 = 25
            verify(orderPayApi).orderPay(any());
        }
    }

    @Test
    @DisplayName("④ 未勾选任何抵扣方式: 纯三方支付, 不查余额不扣款")
    void shouldPayPureThirdWhenNoComboSelected() {
        givenOrder("50.00");
        when(orderPayApi.orderPay(any())).thenReturn(new WxMiniPayResult());
        try (MockedStatic<SecurityUtils> ignored = mockSecurity()) {
            commitOrder.memberPayOrder(command(false, false));

            verify(accountPurseApi, never()).queryComboBalance(any());
            verify(accountPurseApi, never()).deductComboPay(any(), any(), any(), any());
            verify(orderPayApi).orderPay(any());
        }
    }

    @Test
    @DisplayName("⑤ 仅勾选 CCI: 余额不动, CCI 扣至差额上限")
    void shouldSkipBalanceWhenOnlyCciSelected() {
        givenOrder("50.00");
        givenBalances("88.00", "30.00");
        when(orderPayApi.orderPay(any())).thenReturn(new WxMiniPayResult());
        try (MockedStatic<SecurityUtils> ignored = mockSecurity()) {
            commitOrder.memberPayOrder(command(false, true));

            verify(accountPurseApi).queryComboBalance(ACCOUNT_ID);
            assertDeducted(30.0, 0.0);
            verify(orderPayApi).orderPay(any());
        }
    }

    @Test
    @DisplayName("⑥ 扣款失败(余额不足): 整单支付失败, 不拉三方支付")
    void shouldNotCallThirdPayWhenDeductFails() {
        givenOrder("50.00");
        givenBalances("10.00", "15.00");
        try (MockedStatic<SecurityUtils> ignored = mockSecurity()) {
            org.mockito.Mockito.doThrow(new BusinessException(BaseErrorCode.PARAM, "余额不足"))
                    .when(accountPurseApi).deductComboPay(any(), any(), any(), any());

            assertThrows(BusinessException.class, () -> commitOrder.memberPayOrder(command(true, true)));

            verify(orderPayApi, never()).orderPay(any());
        }
    }

    @Test
    @DisplayName("⑦ 拉三方支付失败: 已扣 CCI/余额当场返还, 异常原样抛出")
    void shouldRefundComboWhenThirdPayFails() {
        givenOrder("50.00");
        givenBalances("10.00", "15.00");
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            when(orderPayApi.orderPay(any())).thenThrow(new RuntimeException("mock huifu failure"));

            assertThrows(RuntimeException.class, () -> commitOrder.memberPayOrder(command(true, true)));

            verify(accountPurseApi).refundComboPay(ORDER_NO);
        }
    }

    /**
     * 校验组合支付扣款金额 (Money 无自定义 equals, 捕获实参按数值断言)
     *
     * @param expectedCci     期望 CCI 扣款金额(元)
     * @param expectedBalance 期望余额扣款金额(元)
     */
    private void assertDeducted(double expectedCci, double expectedBalance) {
        ArgumentCaptor<Money> cciCaptor = ArgumentCaptor.forClass(Money.class);
        ArgumentCaptor<Money> balanceCaptor = ArgumentCaptor.forClass(Money.class);
        verify(accountPurseApi).deductComboPay(eq(ORDER_NO), eq(ACCOUNT_ID), cciCaptor.capture(), balanceCaptor.capture());
        assertEquals(expectedCci, cciCaptor.getValue().getAmount().doubleValue());
        assertEquals(expectedBalance, balanceCaptor.getValue().getAmount().doubleValue());
    }

    /**
     * mock 待支付订单 (应付金额可配)
     *
     * @param payAmountStr 应付金额(元)
     */
    private void givenOrder(String payAmountStr) {
        OrderRes orderRes = new OrderRes();
        orderRes.setOrderNo(ORDER_NO);
        OrderAmountVO amount = new OrderAmountVO();
        amount.setPayAmount(Money.of(payAmountStr));
        orderRes.setAmount(amount);
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(orderRes);
    }

    /**
     * mock 会员余额与 CCI 账户快照
     *
     * @param balanceStr 余额账户余额(元)
     * @param cciStr     CCI 账户余额(元)
     */
    private void givenBalances(String balanceStr, String cciStr) {
        MemberComboBalanceDTO comboBalance = new MemberComboBalanceDTO();
        comboBalance.setBalance(Money.of(balanceStr));
        comboBalance.setCci(Money.of(cciStr));
        when(accountPurseApi.queryComboBalance(ACCOUNT_ID)).thenReturn(comboBalance);
    }

    /**
     * 构造会员支付命令
     *
     * @param useBalance 是否使用余额抵扣
     * @param useCci     是否使用 CCI 抵扣
     * @return 支付命令
     */
    private PayMemberOrderCommand command(boolean useBalance, boolean useCci) {
        PayMemberOrderCommand command = new PayMemberOrderCommand();
        command.setOrderNo(ORDER_NO);
        command.setUseBalance(useBalance);
        command.setUseCci(useCci);
        return command;
    }

    /**
     * mock 登录上下文
     */
    private MockedStatic<SecurityUtils> mockSecurity() {
        MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
        return security;
    }
}
