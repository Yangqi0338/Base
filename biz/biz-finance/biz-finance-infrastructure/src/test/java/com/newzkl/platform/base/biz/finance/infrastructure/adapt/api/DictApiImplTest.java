package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.ComputingConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 字典订单配置读取测试
 *
 * <p>充值单笔上下限从字典 {@code ORDER_CONFIG} (1002) 的 {@code rechargeMinAmount}/
 * {@code rechargeMaxAmount} 读取, <b>字典单位分</b> (100 = 1 元); 字典缺键或值损坏时回退
 * 默认 100 / 10000000 分 (1 / 100000 元), 不得让 null 流到校验比较处。</p>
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
    @DisplayName("已配置上下限: JSON 数字按分读出")
    void queryOrderConfig_shouldParseConfiguredRangeInCent() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"autoReceive\":7,\"notRefund\":15,\"autoAgreeRefund\":3,"
                        + "\"virtualSalesVolumeMin\":0,\"virtualSalesVolumeMax\":10,"
                        + "\"rechargeMinAmount\":5000,\"rechargeMaxAmount\":200000}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        // 5000 分 = 50 元, 200000 分 = 2000 元
        assertEquals(5000L, config.getRechargeMinAmount().getCent());
        assertEquals(200000L, config.getRechargeMaxAmount().getCent());
        assertEquals(7, config.getAutoReceive());
    }

    @Test
    @DisplayName("兼容旧写入方: 元字符串 (含小数点) 按元解析")
    void queryOrderConfig_shouldParseLegacyYuanString() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"rechargeMinAmount\":\"50.00\",\"rechargeMaxAmount\":\"2000.00\"}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(5000L, config.getRechargeMinAmount().getCent());
        assertEquals(200000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("纯整数字符串按分解析")
    void queryOrderConfig_shouldParseIntegerStringAsCent() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"rechargeMinAmount\":\"5000\",\"rechargeMaxAmount\":\"200000\"}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(5000L, config.getRechargeMinAmount().getCent());
        assertEquals(200000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("字典未配置: 回退默认 100 / 10000000 分 (1 / 100000 元)")
    void queryOrderConfig_shouldFallbackDefaultsWhenDictMissing() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(null);

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(10_000_000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("旧字典缺 recharge 键: 回退默认 100 / 10000000 分")
    void queryOrderConfig_shouldFallbackDefaultsWhenFieldsMissing() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"autoReceive\":7,\"notRefund\":15,\"autoAgreeRefund\":3,"
                        + "\"virtualSalesVolumeMin\":0,\"virtualSalesVolumeMax\":10}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(10_000_000L, config.getRechargeMaxAmount().getCent());
        assertEquals(7, config.getAutoReceive());
    }

    @Test
    @DisplayName("字典值损坏: 不抛异常, 回退默认区间")
    void queryOrderConfig_shouldFallbackWhenDictValueBroken() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("not-a-json");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(10_000_000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("只配一侧: 缺失一侧单独回退默认")
    void queryOrderConfig_shouldFallbackPerSide() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("{\"rechargeMaxAmount\":5000}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(5000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("算力兑换比例: 已配置时读出整数比例")
    void queryComputingConfig_shouldParseRatio() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("{\"ratio\":100}");

        ComputingConfigVO config = dictApi.queryComputingConfig();

        assertEquals(100, config.getRatio());
    }

    @Test
    @DisplayName("算力兑换比例: 字典未配置时返回 null, 不内置默认比例")
    void queryComputingConfig_shouldReturnNullRatioWhenMissing() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(null);

        assertNull(dictApi.queryComputingConfig().getRatio());
    }

    @Test
    @DisplayName("算力兑换比例: 字典值损坏时返回 null, 不抛异常")
    void queryComputingConfig_shouldReturnNullRatioWhenBroken() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("not-a-json");

        assertNull(dictApi.queryComputingConfig().getRatio());
    }
}
