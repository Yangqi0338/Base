package com.newzkl.platform.base.biz.finance.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.facade.model.PaymentRecordRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PaymentRecordRpcVO;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentQuery;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MMT 全量支付记录查询")
class PayProviderMmtPaymentRecordTest {

    @Mock
    private PaymentDomain paymentDomain;
    @Mock
    private AccountPurseDomain purseDomain;
    @Mock
    private AccountPurseConfigDomain purseConfigDomain;
    @Mock
    private CashPayService cashPayService;
    @Mock
    private MessageApi messageApi;
    @Mock
    private AccountApi accountApi;

    @InjectMocks
    private PayProvider payProvider;

    @Test
    @DisplayName("充值记录: 映射筛选条件与分页结果")
    void paymentRecordMapsFiltersAndResult() {
        PaymentVO payment = new PaymentVO();
        payment.setAccountId(5L);
        payment.setAccountName("渠道商戊");
        payment.setOrderNo("ORDER-5");
        payment.setTradeNo("TRADE-5");
        payment.setPayAmount(Money.of("66"));
        payment.setPayState(PaymentEnum.PayState.SUCCESS);
        payment.setPayTime(LocalDateTime.of(2026, 12, 18, 9, 0));
        Page<PaymentVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(payment));
        when(paymentDomain.tradeOrderQuery(any(PaymentQuery.class))).thenReturn(page);
        PaymentRecordRpcQuery query = new PaymentRecordRpcQuery();
        query.setConsumeType(EarningsEnum.ConsumeType.RECHARGE);
        query.setOrderNo("ORDER-5");
        query.setPayState(PaymentEnum.PayState.SUCCESS);
        query.setPayTimeStart(LocalDateTime.of(2026, 12, 1, 0, 0));
        query.setPayTimeEnd(LocalDateTime.of(2026, 12, 18, 23, 59));
        query.setPageNo(1);
        query.setPageSize(10);

        Page<PaymentRecordRpcVO> result = payProvider.queryPaymentRecordPage(query);

        ArgumentCaptor<PaymentQuery> captor = ArgumentCaptor.forClass(PaymentQuery.class);
        verify(paymentDomain).tradeOrderQuery(captor.capture());
        PaymentQuery captured = captor.getValue();
        assertEquals(EarningsEnum.ConsumeType.RECHARGE, captured.getConsumeType());
        assertNull(captured.getAccountId());
        assertNull(captured.getIdentity());
        assertEquals(List.of("ORDER-5"), captured.getOrderNoList());
        assertEquals(PaymentEnum.PayState.SUCCESS, captured.getPayState());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), captured.getPayTimeStart());
        assertEquals(5L, result.getRecords().get(0).getAccountId());
        assertEquals("渠道商戊", result.getRecords().get(0).getAccountName());
        assertNull(result.getRecords().get(0).getPackageName());
    }

    @Test
    @DisplayName("支付记录: 按当前页账号批量回填客户头像")
    void paymentRecordFillsAccountHead() {
        PaymentVO payment = new PaymentVO();
        payment.setAccountId(5L);
        Page<PaymentVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(payment));
        when(paymentDomain.tradeOrderQuery(any(PaymentQuery.class))).thenReturn(page);
        AccountGroupVO account = new AccountGroupVO();
        account.setId(5L);
        account.setHead("head-5");
        when(accountApi.accounts(isNull(), eq(List.of(5L)))).thenReturn(List.of(account));
        PaymentRecordRpcQuery query = new PaymentRecordRpcQuery();
        query.setConsumeType(EarningsEnum.ConsumeType.RECHARGE);

        Page<PaymentRecordRpcVO> result = payProvider.queryPaymentRecordPage(query);

        assertEquals("head-5", result.getRecords().get(0).getAccountHead());
    }

    @Test
    @DisplayName("支付记录: 账号域查询失败时头像降级为空且不阻断分页")
    void paymentRecordDegradesAccountHeadOnAccountError() {
        PaymentVO payment = new PaymentVO();
        payment.setAccountId(6L);
        payment.setAccountName("渠道商庚");
        Page<PaymentVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(payment));
        when(paymentDomain.tradeOrderQuery(any(PaymentQuery.class))).thenReturn(page);
        when(accountApi.accounts(isNull(), eq(List.of(6L)))).thenThrow(new RuntimeException("account down"));
        PaymentRecordRpcQuery query = new PaymentRecordRpcQuery();
        query.setConsumeType(EarningsEnum.ConsumeType.RECHARGE);

        Page<PaymentRecordRpcVO> result = payProvider.queryPaymentRecordPage(query);

        assertEquals("渠道商庚", result.getRecords().get(0).getAccountName());
        assertNull(result.getRecords().get(0).getAccountHead());
    }

    @Test
    @DisplayName("商品席位购买记录: 解析套餐名称")
    void goodsSeatRecordParsesPackageName() {
        PaymentVO payment = new PaymentVO();
        payment.setOrderNo("SEAT-1");
        payment.setOrderInfo("{\"seatPackageName\":\"基础席位包\",\"purchaseNum\":10}");
        Page<PaymentVO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(payment));
        when(paymentDomain.tradeOrderQuery(any(PaymentQuery.class))).thenReturn(page);
        PaymentRecordRpcQuery query = new PaymentRecordRpcQuery();
        query.setConsumeType(EarningsEnum.ConsumeType.GOODS_SEAT);

        Page<PaymentRecordRpcVO> result = payProvider.queryPaymentRecordPage(query);

        assertEquals("基础席位包", result.getRecords().get(0).getPackageName());
    }

    @Test
    @DisplayName("非法消费类型拒绝")
    void paymentRecordRejectsUnsupportedConsumeType() {
        PaymentRecordRpcQuery query = new PaymentRecordRpcQuery();
        query.setConsumeType(EarningsEnum.ConsumeType.GOODS);

        assertThrows(BusinessException.class, () -> payProvider.queryPaymentRecordPage(query));
    }
}
