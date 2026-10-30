package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.CourseApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.NotifyApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.OrderApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.PackOrderApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayCloseRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code CashPayServiceImpl.closeTimeoutPayments} 超时关单测试
 *
 * <p>关单基准已从「最后更新时间」改为支付单落库时预写的 {@code cancel_time}:
 * 查询上界由编排层传「当前时刻」, 不再由调用方传超时分钟数, 因而 XxlJob 原有的分钟参数失效、
 * TTL 改由 Nacos {@code platform.fi.payment.cancel-minutes} 控制。本测试锁定三处行为:
 * ①查询上界是当前时刻而非 now-minus-N; ②汇付原交易已成功不关单 (留人工核查);
 * ③汇付关单成功或查无交易才关本地单。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("支付单超时关单")
class CashPayServiceImplTimeoutCloseTest {

    @Mock
    private PaymentDomain orderPayService;

    @Mock
    private AccountPurseDomain accountPurseService;

    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;

    @Mock
    private DictApi dictApi;

    @Mock
    private GoodsSeatService goodsSeatService;

    @Mock
    private NotifyApi notifyApi;

    @Mock
    private CourseApi courseApi;

    @Mock
    private AccountApi accountApi;

    @Mock
    private StoreApi storeApi;

    @Mock
    private PackOrderApi packOrderApi;

    @Mock
    private OrderApi orderApi;

    private MockedStatic<HuiFuMethod> huiFuMethod;

    private CashPayServiceImpl cashPayService;

    @BeforeEach
    void setUp() {
        cashPayService = new CashPayServiceImpl(orderPayService, accountPurseService, accountPurseConfigDomain,
                dictApi, goodsSeatService, notifyApi, courseApi, accountApi, storeApi, packOrderApi, orderApi);
        huiFuMethod = mockStatic(HuiFuMethod.class);
    }

    @AfterEach
    void tearDown() {
        huiFuMethod.close();
    }

    @Test
    @DisplayName("查询上界为当前时刻: 取消时刻已到且汇付初始则关闭")
    void closeWhenCancelTimeReached() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(payment("T001", LocalDateTime.now().minusMinutes(1))));
        huiFuMethod.when(() -> HuiFuMethod.close(any())).thenReturn(closeRes("S", "I"));
        when(orderPayService.closePending(anyString())).thenReturn(true);

        LocalDateTime before = LocalDateTime.now();
        int closed = cashPayService.closeTimeoutPayments();
        LocalDateTime after = LocalDateTime.now();

        assertEquals(1, closed);
        verify(orderPayService).closePending("T001");
        // 上界必须是「当前时刻」——不再由 job 参数换算 now-minus-N
        verify(orderPayService).listTimeoutPending(
                argThat(cancelTimeBefore -> !cancelTimeBefore.isBefore(before) && !cancelTimeBefore.isAfter(after)),
                eq(200));
    }

    @Test
    @DisplayName("汇付已成功: 不关单, 留人工核查")
    void skipWhenHuifuSucceeded() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(payment("T002", LocalDateTime.now().minusMinutes(5))));
        huiFuMethod.when(() -> HuiFuMethod.close(any())).thenReturn(closeRes("S", "S"));

        int closed = cashPayService.closeTimeoutPayments();

        assertEquals(0, closed);
        verify(orderPayService, never()).closePending(anyString());
    }

    @Test
    @DisplayName("汇付处理中: 跳过关闭, 留待下轮")
    void skipWhenHuifuProcessing() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(payment("T003", LocalDateTime.now().minusMinutes(5))));
        huiFuMethod.when(() -> HuiFuMethod.close(any())).thenReturn(closeRes("P", "I"));

        assertEquals(0, cashPayService.closeTimeoutPayments());
        verify(orderPayService, never()).closePending(anyString());
    }

    @Test
    @DisplayName("汇付关单无响应: 跳过关闭, 留待下轮")
    void skipWhenCloseNoResponse() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(payment("T004", LocalDateTime.now().minusMinutes(5))));
        // 查询返回空代表失败/缺标识, 编排层应跳过
        huiFuMethod.when(() -> HuiFuMethod.close(any())).thenReturn(null);

        assertEquals(0, cashPayService.closeTimeoutPayments());
        verify(orderPayService, never()).closePending(anyString());
    }

    @Test
    @DisplayName("无到点支付单: 空转不报错")
    void closeNothingWhenNoDuePayment() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt())).thenReturn(List.of());

        assertEquals(0, cashPayService.closeTimeoutPayments());
        verify(orderPayService, never()).closePending(anyString());
    }

    @Test
    @DisplayName("汇付查无此交易: 视为未支付, 关闭")
    void closeWhenTradeNotFound() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(payment("T005", LocalDateTime.now().minusMinutes(5))));
        huiFuMethod.when(() -> HuiFuMethod.close(any()))
                .thenReturn(closeRes("20000004", false, null, null));
        when(orderPayService.closePending("T005")).thenReturn(true);

        int closed = cashPayService.closeTimeoutPayments();

        assertEquals(1, closed);
        verify(orderPayService).closePending("T005");
    }

    @Test
    @DisplayName("汇付关单失败: 跳过关闭, 留人工")
    void skipWhenCloseFailed() {
        when(orderPayService.listTimeoutPending(any(LocalDateTime.class), anyInt()))
                .thenReturn(List.of(payment("T006", LocalDateTime.now().minusMinutes(5))));
        huiFuMethod.when(() -> HuiFuMethod.close(any()))
                .thenReturn(closeRes("10000018", false, null, null));

        assertEquals(0, cashPayService.closeTimeoutPayments());
        verify(orderPayService, never()).closePending(anyString());
    }

    /**
     * 构造汇付关单成功返回
     *
     * @param transStat    关单状态
     * @param orgTransStat 原交易状态
     * @return 汇付关单结果
     */
    private HuiFuPayCloseRes closeRes(String transStat, String orgTransStat) {
        return closeRes("00000000", true, transStat, orgTransStat);
    }

    /**
     * 构造汇付关单返回
     *
     * @param respCode     汇付业务码
     * @param success      是否受理成功
     * @param transStat    关单状态
     * @param orgTransStat 原交易状态
     * @return 汇付关单结果
     */
    private HuiFuPayCloseRes closeRes(String respCode, boolean success, String transStat, String orgTransStat) {
        HuiFuPayCloseRes res = new HuiFuPayCloseRes();
        res.setRespCode(respCode);
        res.setRespState(success ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO);
        res.setTransStat(transStat);
        res.setOrgTransStat(orgTransStat);
        return res;
    }

    /**
     * 构造待支付支付单
     *
     * <p>不设 {@code tripartiteTradeNo}: 走 {@code createTime} 兜底拼查询标识, 覆盖该分支。</p>
     *
     * @param tradeNo    支付单号
     * @param cancelTime 预写的取消时刻
     * @return 支付单
     */
    private PaymentVO payment(String tradeNo, LocalDateTime cancelTime) {
        PaymentVO payment = new PaymentVO();
        payment.setTradeNo(tradeNo);
        payment.setOrderNo("ORD-" + tradeNo);
        payment.setPayState(PaymentEnum.PayState.PENDING);
        payment.setCreateTime(LocalDateTime.now().minusMinutes(30));
        payment.setCancelTime(cancelTime);
        return payment;
    }
}
