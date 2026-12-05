package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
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
 * CCI 入账逻辑配置读取测试
 *
 * <p>字典 {@code CCI_INCOME_CONFIG} (1017) 初始单价按分存储、接口回转 Money;
 * 未配置或 JSON 非法时返回空配置对象</p>
 *
 * @author noah
 */
@DisplayName("CCI 入账逻辑配置读取")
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
}
