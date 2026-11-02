package com.newzkl.platform.base.biz.finance.domain.hf;

import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code HuiFuMethod} 单笔充值上下限复核测试
 *
 * <p>上下限来源已从 {@code FinanceProperties} 静态值改为调用方传入的字典
 * {@code ORDER_CONFIG} 值 ({@code rechargeMinAmount}/{@code rechargeMaxAmount}, Money 分);
 * 未传时回退默认 100~10000000 分 (1~100000 元)。</p>
 *
 * @author KC
 */
class HuiFuMethodRechargeLimitTest {

    private HuiFuApi api;

    @BeforeEach
    void setUpApi() {
        api = mock(HuiFuApi.class);
        // 三方调用以哨兵异常代替真实请求, 抛出即证明已越过金额校验
        when(api.pay(any())).thenThrow(new IllegalStateException("huifu-api-called"));
        new HuiFuMethod().setHuiFuApi(api);
    }

    @Test
    @DisplayName("拉起支付: 未透传配置时按默认 1~100000 元复核, 越界在调用汇付前拒绝")
    void payShouldRejectRechargeOutOfRangeBeforeCallingApi() {
        BusinessException channel = assertThrows(BusinessException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.RECHARGE, "100001", null, null)));
        BusinessException supplier = assertThrows(BusinessException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.SUPPLIER_RECHARGE, "0.5", null, null)));

        assertTrue(channel.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        assertTrue(supplier.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        assertEquals("单笔充值金额须在1元至100000元之间", channel.getMessage());
        verify(api, never()).pay(any());
    }

    @Test
    @DisplayName("拉起支付: 默认区间内照常调用汇付")
    void payShouldCallApiWhenRechargeInRange() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.RECHARGE, "100000", null, null)));

        assertEquals("huifu-api-called", ex.getMessage());
    }

    @Test
    @DisplayName("拉起支付: 透传字典配置 1000~50000 分 (10~500 元) 后按新区间复核")
    void payShouldUsePassedRange() {
        IllegalStateException inRange = assertThrows(IllegalStateException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.RECHARGE, "200", 1_000L, 50_000L)));
        assertEquals("huifu-api-called", inRange.getMessage());

        BusinessException tooLow = assertThrows(BusinessException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.RECHARGE, "9", 1_000L, 50_000L)));
        BusinessException tooHigh = assertThrows(BusinessException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.RECHARGE, "501", 1_000L, 50_000L)));

        assertEquals("单笔充值金额须在10元至500元之间", tooLow.getMessage());
        assertTrue(tooHigh.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        // 区间内那笔已放到三方, 越界两笔未触达: 总调用次数仍为 1
        verify(api, times(1)).pay(any());
    }

    @Test
    @DisplayName("拉起支付: 非充值类消费不受充值上下限约束")
    void payShouldNotLimitNonRechargeConsume() {
        IllegalStateException goods = assertThrows(IllegalStateException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.GOODS, "200000", null, null)));
        IllegalStateException course = assertThrows(IllegalStateException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.COURSE, "0.5", null, null)));

        assertEquals("huifu-api-called", goods.getMessage());
        assertEquals("huifu-api-called", course.getMessage());
    }

    @Test
    @DisplayName("拉起支付: 区块链账户充值按充值类复核, 越界在调用汇付前拒绝")
    void payShouldRejectBlockChainRechargeOutOfRangeBeforeCallingApi() {
        BusinessException low = assertThrows(BusinessException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.BLOCK_CHAIN_RECHARGE, "0.5", null, null)));
        BusinessException high = assertThrows(BusinessException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.BLOCK_CHAIN_RECHARGE, "100001", null, null)));

        assertTrue(low.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        assertTrue(high.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        verify(api, never()).pay(any());
    }

    @Test
    @DisplayName("拉起支付: 区块链账户充值区间内照常调用汇付")
    void payShouldCallApiWhenBlockChainRechargeInRange() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.BLOCK_CHAIN_RECHARGE, "100", null, null)));

        assertEquals("huifu-api-called", ex.getMessage());
    }

    @Test
    @DisplayName("直接调用: 空配置回退默认区间")
    void assertShouldFallbackToDefaultWhenAmountsNull() {
        assertDoesNotThrow(() -> HuiFuMethod.assertRechargeAmountInRange(
                EarningsEnum.ConsumeType.RECHARGE, Money.of("100000"), null, null));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> HuiFuMethod.assertRechargeAmountInRange(
                        EarningsEnum.ConsumeType.RECHARGE, Money.of("100001"), null, null));
        assertEquals("单笔充值金额须在1元至100000元之间", ex.getMessage());
    }

    @Test
    @DisplayName("直接调用: 配置下界大于上界时回退默认区间, 不锁死充值")
    void assertShouldFallbackWhenRangeReversed() {
        assertDoesNotThrow(() -> HuiFuMethod.assertRechargeAmountInRange(
                EarningsEnum.ConsumeType.RECHARGE, Money.of("100"), Money.of(50_000L), Money.of(1_000L)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> HuiFuMethod.assertRechargeAmountInRange(
                        EarningsEnum.ConsumeType.RECHARGE, Money.of("100001"),
                        Money.of(50_000L), Money.of(1_000L)));
        assertEquals("单笔充值金额须在1元至100000元之间", ex.getMessage());
    }

    private HuiFuPayReq payReq(EarningsEnum.ConsumeType consumeType, String yuan,
                               Long minCent, Long maxCent) {
        HuiFuPayReq req = new HuiFuPayReq();
        req.setTradeNo("T001");
        req.setGoodsInfo("测试");
        req.setTradeType(HuifuEnum.HuiFuTradeType.A_NATIVE);
        req.setPayAmount(Money.of(yuan));
        req.setConsumeType(consumeType);
        if (minCent != null) {
            req.setRechargeMinAmount(Money.of(minCent));
        }
        if (maxCent != null) {
            req.setRechargeMaxAmount(Money.of(maxCent));
        }
        return req;
    }
}
