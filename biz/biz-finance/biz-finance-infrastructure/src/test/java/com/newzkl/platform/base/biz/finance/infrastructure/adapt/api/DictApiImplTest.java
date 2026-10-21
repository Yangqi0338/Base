package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 字典订单配置读取测试
 *
 * <p>充值单笔上下限从字典 {@code ORDER_CONFIG} (1002) 的 {@code rechargeMinAmount}/
 * {@code rechargeMaxAmount} 读取; 旧字典缺键或值损坏时回退默认 1 / 100000 元, 不得让 null
 * 流到校验比较处。</p>
 *
 * @author KC
 */
@DisplayName("订单配置字典读取")
class DictApiImplTest {

    private IDictFacade dictFacade;

    private DictApiImpl dictApi;

    @BeforeEach
    void setUp() {
        dictFacade = mock(IDictFacade.class);
        dictApi = new DictApiImpl();
        ReflectionTestUtils.setField(dictApi, "dictFacade", dictFacade);
    }

    @Test
    @DisplayName("已配置上下限: 原样读出 (单位元)")
    void queryOrderConfig_shouldParseConfiguredRange() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"autoReceive\":7,\"notRefund\":15,\"autoAgreeRefund\":3,"
                        + "\"virtualSalesVolumeMin\":0,\"virtualSalesVolumeMax\":10,"
                        + "\"rechargeMinAmount\":50,\"rechargeMaxAmount\":2000}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        assertEquals(0, config.getRechargeMinAmount().compareTo(new BigDecimal("50")));
        assertEquals(0, config.getRechargeMaxAmount().compareTo(new BigDecimal("2000")));
        assertEquals(7, config.getAutoReceive());
    }

    @Test
    @DisplayName("字典未配置: 回退默认 1 / 100000 元")
    void queryOrderConfig_shouldFallbackDefaultsWhenDictMissing() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(null);

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        assertEquals(0, config.getRechargeMinAmount().compareTo(new BigDecimal("1")));
        assertEquals(0, config.getRechargeMaxAmount().compareTo(new BigDecimal("100000")));
    }

    @Test
    @DisplayName("旧字典缺 recharge 键: 回退默认 1 / 100000 元")
    void queryOrderConfig_shouldFallbackDefaultsWhenFieldsMissing() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"autoReceive\":7,\"notRefund\":15,\"autoAgreeRefund\":3,"
                        + "\"virtualSalesVolumeMin\":0,\"virtualSalesVolumeMax\":10}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(0, config.getRechargeMinAmount().compareTo(new BigDecimal("1")));
        assertEquals(0, config.getRechargeMaxAmount().compareTo(new BigDecimal("100000")));
        assertEquals(7, config.getAutoReceive());
    }

    @Test
    @DisplayName("字典值损坏: 不抛异常, 回退默认区间")
    void queryOrderConfig_shouldFallbackWhenDictValueBroken() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("not-a-json");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        assertEquals(0, config.getRechargeMinAmount().compareTo(new BigDecimal("1")));
        assertEquals(0, config.getRechargeMaxAmount().compareTo(new BigDecimal("100000")));
    }

    @Test
    @DisplayName("只配一侧: 缺失一侧单独回退默认")
    void queryOrderConfig_shouldFallbackPerSide() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("{\"rechargeMaxAmount\":5000}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(0, config.getRechargeMinAmount().compareTo(new BigDecimal("1")));
        assertEquals(0, config.getRechargeMaxAmount().compareTo(new BigDecimal("5000")));
    }
}
