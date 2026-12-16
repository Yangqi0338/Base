package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 入账逻辑配置读写测试
 *
 * <p>字典 {@code CCI_INCOME_CONFIG} (1017) 初始单价按分存储、接口回转 Money;
 * 未配置或 JSON 非法时返回空配置对象; 保存只写 1017 的 7 个配置键</p>
 *
 * @author noah
 */
@DisplayName("CCI 入账逻辑配置读写")
class DictApiImplCciIncomeConfigTest {

    private IDictFacade dictFacade;

    private DictApiImpl dictApi;

    @BeforeEach
    void setUp() {
        dictFacade = mock(IDictFacade.class);
        dictApi = new DictApiImpl();
        ReflectionTestUtils.setField(dictApi, "dictFacade", dictFacade);
    }

    @Test
    @DisplayName("已配置: 初始单价按分转 Money, 比例原值返回")
    void queryCciIncomeConfig_shouldParseConfiguredValues() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"initialUnitPrice\":150,\"userArrivalRatio\":100,\"capitalEntryRatio\":100,"
                        + "\"virtualCapitalEntryRatio\":70,\"withdrawFeeRatio\":10,"
                        + "\"withdrawCapitalPoolRatio\":50,\"withdrawVirtualPoolRatio\":50}");

        CciIncomeConfigVO config = dictApi.queryCciIncomeConfig();

        assertNotNull(config);
        assertNotNull(config.getInitialUnitPrice());
        assertEquals(150L, config.getInitialUnitPrice().getCent());
        assertEquals(0, config.getUserArrivalRatio().compareTo(new java.math.BigDecimal("100")));
        assertEquals(0, config.getVirtualCapitalEntryRatio().compareTo(new java.math.BigDecimal("70")));
    }

    @Test
    @DisplayName("未配置: 返回空配置对象")
    void queryCciIncomeConfig_missing_shouldReturnEmpty() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(null);

        CciIncomeConfigVO config = dictApi.queryCciIncomeConfig();

        assertNotNull(config);
        assertNull(config.getInitialUnitPrice());
        assertNull(config.getUserArrivalRatio());
    }

    @Test
    @DisplayName("JSON 非法: 返回空配置对象且不抛错")
    void queryCciIncomeConfig_invalidJson_shouldReturnEmpty() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("{not-json");

        CciIncomeConfigVO config = dictApi.queryCciIncomeConfig();

        assertNotNull(config);
        assertNull(config.getInitialUnitPrice());
    }

    @Test
    @DisplayName("保存: 单价写分, 只写 1017 的 7 个配置键")
    void saveCciIncomeConfig_shouldWriteCentAndConfigKeys() {
        dictApi.saveCciIncomeConfig(fullConfig());

        ArgumentCaptor<DictRpcReq> captor = ArgumentCaptor.forClass(DictRpcReq.class);
        verify(dictFacade).set(captor.capture());
        assertEquals(DictEnum.Key.CCI_INCOME_CONFIG.getCode(), captor.getValue().getCode());

        JSONObject saved = JSONUtil.parseObj(captor.getValue().getValue());
        assertEquals(1L, saved.getLong("initialUnitPrice"));
        assertEquals(0, saved.getBigDecimal("virtualCapitalEntryRatio").compareTo(new BigDecimal("80")));
        assertEquals(7, saved.size());
        assertFalse(saved.containsKey("capitalPool"));
        assertFalse(saved.containsKey("virtualPool"));
    }

    @Test
    @DisplayName("保存后查询回环一致")
    void saveThenQuery_shouldRoundTrip() {
        dictApi.saveCciIncomeConfig(fullConfig());

        ArgumentCaptor<DictRpcReq> captor = ArgumentCaptor.forClass(DictRpcReq.class);
        verify(dictFacade).set(captor.capture());
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(captor.getValue().getValue());

        CciIncomeConfigVO result = dictApi.queryCciIncomeConfig();

        assertEquals(1L, result.getInitialUnitPrice().getCent());
        assertEquals(0, result.getWithdrawFeeRatio().compareTo(new BigDecimal("100")));
        assertEquals(0, result.getVirtualCapitalEntryRatio().compareTo(new BigDecimal("80")));
    }

    private CciIncomeConfigVO fullConfig() {
        CciIncomeConfigVO config = new CciIncomeConfigVO();
        config.setInitialUnitPrice(Money.of(1L));
        config.setUserArrivalRatio(new BigDecimal("100"));
        config.setCapitalEntryRatio(new BigDecimal("100"));
        config.setVirtualCapitalEntryRatio(new BigDecimal("80"));
        config.setWithdrawFeeRatio(new BigDecimal("100"));
        config.setWithdrawCapitalPoolRatio(new BigDecimal("100"));
        config.setWithdrawVirtualPoolRatio(new BigDecimal("100"));
        return config;
    }
}
