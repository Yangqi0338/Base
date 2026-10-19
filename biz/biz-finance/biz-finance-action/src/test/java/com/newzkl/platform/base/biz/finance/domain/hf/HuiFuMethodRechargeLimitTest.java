package com.newzkl.platform.base.biz.finance.domain.hf;

import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayReq;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code HuiFuMethod} 单笔充值上下限复核测试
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

    @AfterEach
    void restoreProperties() {
        FinanceProperties properties = new FinanceProperties();
        properties.setRechargeMinAmount(new BigDecimal("1"));
        properties.setRechargeMaxAmount(new BigDecimal("100000"));
    }

    @Test
    @DisplayName("校验: 含边界放行, 越界与未设置金额拒绝")
    void checkRechargeAmountShouldEnforceInclusiveBounds() {
        assertDoesNotThrow(() -> HuiFuMethod.checkRechargeAmount(Money.of("1")));
        assertDoesNotThrow(() -> HuiFuMethod.checkRechargeAmount(Money.of("100000")));

        assertOutOfRange(Money.of("0.99"));
        assertOutOfRange(Money.of("100000.01"));
        assertOutOfRange(Money.nullVal());
        assertOutOfRange(null);
    }

    @Test
    @DisplayName("校验: 上下限随 FinanceProperties 配置变化")
    void checkRechargeAmountShouldFollowProperties() {
        FinanceProperties properties = new FinanceProperties();
        properties.setRechargeMinAmount(new BigDecimal("10"));
        properties.setRechargeMaxAmount(new BigDecimal("500.50"));

        PlatformException ex = assertThrows(PlatformException.class,
                () -> HuiFuMethod.checkRechargeAmount(Money.of("600")));

        assertEquals("单笔充值金额须在10元至500.5元之间", ex.getMessage());
        assertOutOfRange(Money.of("9.99"));
        assertDoesNotThrow(() -> HuiFuMethod.checkRechargeAmount(Money.of("500.50")));
    }

    @Test
    @DisplayName("拉起支付: 充值类越界在调用汇付前拒绝")
    void payShouldRejectRechargeOutOfRangeBeforeCallingApi() {
        PlatformException channel = assertThrows(PlatformException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.RECHARGE, "100001")));
        PlatformException supplier = assertThrows(PlatformException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.SUPPLIER_RECHARGE, "0.5")));

        assertTrue(channel.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        assertTrue(supplier.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
        verify(api, never()).pay(any());
    }

    @Test
    @DisplayName("拉起支付: 充值类在范围内照常调用汇付")
    void payShouldCallApiWhenRechargeInRange() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.RECHARGE, "100000")));

        assertEquals("huifu-api-called", ex.getMessage());
    }

    @Test
    @DisplayName("拉起支付: 非充值类消费不受充值上下限约束")
    void payShouldNotLimitNonRechargeConsume() {
        IllegalStateException goods = assertThrows(IllegalStateException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.GOODS, "200000")));
        IllegalStateException course = assertThrows(IllegalStateException.class,
                () -> HuiFuMethod.pay(payReq(EarningsEnum.ConsumeType.COURSE, "0.5")));

        assertEquals("huifu-api-called", goods.getMessage());
        assertEquals("huifu-api-called", course.getMessage());
    }

    private void assertOutOfRange(Money amount) {
        PlatformException ex = assertThrows(PlatformException.class, () -> HuiFuMethod.checkRechargeAmount(amount));
        assertTrue(ex.equalsCode(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE));
    }

    private HuiFuPayReq payReq(EarningsEnum.ConsumeType consumeType, String yuan) {
        HuiFuPayReq req = new HuiFuPayReq();
        req.setTradeNo("T001");
        req.setGoodsInfo("测试");
        req.setTradeType(HuifuEnum.HuiFuTradeType.A_NATIVE);
        req.setPayAmount(Money.of(yuan));
        req.setConsumeType(consumeType);
        return req;
    }
}
