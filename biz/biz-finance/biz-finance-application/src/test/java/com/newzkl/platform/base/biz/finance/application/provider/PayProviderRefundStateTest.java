package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuRefundRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.MemberRefundRes;
import com.newzkl.platform.base.common.ddd.facade.SellAfterRefundQueryReq;
import com.newzkl.platform.base.common.ddd.facade.SellAfterRefundReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * 汇付退款受理状态解析测试
 *
 * <p>resp_code 00000100(交易正在处理中)与 resp_code 00000000 + trans_stat P 均为未终态,
 * 不能让调用方当成失败抛出, 也不能直接按成功收尾</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("汇付退款受理状态解析")
class PayProviderRefundStateTest {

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

    @Test
    @DisplayName("resp_code 00000100 交易正在处理中: 返回处理中, 不产生退款警告")
    void processingCodeShouldBePending() {
        MemberRefundRes res = sellAfterRefund("00000100", null);

        assertEquals(HuifuEnum.HuiFuResState.P, res.getRefundState());
        assertNull(res.getRefundWarnMsg());
    }

    @Test
    @DisplayName("resp_code 处理成功但 trans_stat 为 P: 返回处理中")
    void successCodeWithProcessingTransStatShouldBePending() {
        MemberRefundRes res = sellAfterRefund("00000000", "P");

        assertEquals(HuifuEnum.HuiFuResState.P, res.getRefundState());
        assertNull(res.getRefundWarnMsg());
    }

    @Test
    @DisplayName("resp_code 处理成功且 trans_stat 为 S: 返回成功")
    void successCodeWithSuccessTransStatShouldBeSuccess() {
        MemberRefundRes res = sellAfterRefund("00000000", "S");

        assertEquals(HuifuEnum.HuiFuResState.S, res.getRefundState());
        assertNull(res.getRefundWarnMsg());
    }

    @Test
    @DisplayName("trans_stat 为 F: 返回失败并带响应描述")
    void failTransStatShouldBeFail() {
        MemberRefundRes res = sellAfterRefund("00000000", "F");

        assertEquals(HuifuEnum.HuiFuResState.F, res.getRefundState());
        assertEquals("描述", res.getRefundWarnMsg());
    }

    @Test
    @DisplayName("resp_code 业务失败: 返回失败并带响应描述")
    void failRespCodeShouldBeFail() {
        MemberRefundRes res = sellAfterRefund("10000002", null);

        assertEquals(HuifuEnum.HuiFuResState.F, res.getRefundState());
        assertEquals("描述", res.getRefundWarnMsg());
    }

    @Test
    @DisplayName("退款查询 trans_stat 为 S: 返回成功")
    void refundQueryShouldMapTransStat() {
        HuiFuRefundRes huiFuRes = huiFuRes("00000000", "S");
        try (MockedStatic<HuiFuMethod> huiFuMethod = mockStatic(HuiFuMethod.class)) {
            huiFuMethod.when(() -> HuiFuMethod.refundQuery("HF-1")).thenReturn(huiFuRes);

            MemberRefundRes res = provider().sellAfterRefundQuery(new SellAfterRefundQueryReq("HF-1"));

            assertEquals(HuifuEnum.HuiFuResState.S, res.getRefundState());
        }
    }

    /**
     * 以给定汇付返回执行售后打款
     *
     * @param respCode  汇付业务返回码
     * @param transStat 汇付交易状态
     * @return 打款结果
     */
    private MemberRefundRes sellAfterRefund(String respCode, String transStat) {
        when(paymentDomain.tradeOrderQueryByOrderNo("ORDER-1")).thenReturn(tradeOrder());
        PayProvider provider = spy(provider());
        doReturn(huiFuRes(respCode, transStat)).when(provider)
                .refund(any(SellAfterRefundReq.class), anyString(), any(LocalDateTime.class));

        return provider.sellAfterRefund(req());
    }

    private PayProvider provider() {
        return new PayProvider(paymentDomain, purseDomain, purseConfigDomain, cashPayService, messageApi, accountApi);
    }

    private TradeOrderInfoRes tradeOrder() {
        TradeOrderInfoRes res = new TradeOrderInfoRes();
        res.setTradeNo("TRADE-1");
        res.setPayTime(LocalDateTime.of(2026, 10, 1, 12, 0));
        return res;
    }

    private HuiFuRefundRes huiFuRes(String respCode, String transStat) {
        HuiFuRefundRes res = new HuiFuRefundRes();
        res.setRespCode(respCode);
        res.setRespDesc("描述");
        res.setTransStat(transStat);
        res.setTripartiteNo("HF-1");
        return res;
    }

    private SellAfterRefundReq req() {
        SellAfterRefundReq req = new SellAfterRefundReq();
        req.setAccountId(44L);
        req.setOrderNo("ORDER-1");
        req.setSellAfterOrderNo("REFUND-1");
        req.setRefundAmount(Money.of(10_000L));
        req.setServiceAmount(Money.of(500L));
        req.setMarginAmount(Money.of(4_000L));
        return req;
    }
}
