package com.newzkl.platform.base.biz.sys.action.controller;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.model.dict.req.DictReq;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI入账逻辑配置控制器测试
 *
 * <p>字典 {@code CCI_INCOME_CONFIG} (1017) 的初始单价按分存储、接口按元;
 * A1/B2 为大于 0 且不超过 100 的百分数, 其余比例为 0-100 百分数;
 * 保存时字段必填, 资金池/虚拟池不进入本配置</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI入账逻辑配置")
class CciIncomeConfigControllerTest {

    private static final long CCI_INCOME_CONFIG_CODE = DictEnum.Key.CCI_INCOME_CONFIG.getCode();

    @Mock
    private DictDomain dictDomain;

    @InjectMocks
    private ConfigController configController;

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

    private String fullConfigJson() {
        return "{\"initialUnitPrice\":1,\"userArrivalRatio\":100,\"capitalEntryRatio\":100,"
                + "\"virtualCapitalEntryRatio\":80,\"withdrawFeeRatio\":100,"
                + "\"withdrawCapitalPoolRatio\":100,\"withdrawVirtualPoolRatio\":100}";
    }

    @Test
    @DisplayName("cciIncomeConfigGet: 字典未配置返回空对象")
    void getWithoutDictShouldReturnEmptyConfig() {
        when(dictDomain.dictVOByCode(CCI_INCOME_CONFIG_CODE)).thenReturn(null);

        CciIncomeConfigVO config = configController.cciIncomeConfigGet().getData();

        assertNotNull(config);
        assertNull(config.getInitialUnitPrice());
        assertNull(config.getUserArrivalRatio());
        assertNull(config.getWithdrawVirtualPoolRatio());
    }

    @Test
    @DisplayName("cciIncomeConfigGet: 字典值为空返回空对象")
    void getWithEmptyValueShouldReturnEmptyConfig() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("");
        when(dictDomain.dictVOByCode(CCI_INCOME_CONFIG_CODE)).thenReturn(dictRes);

        CciIncomeConfigVO config = configController.cciIncomeConfigGet().getData();

        assertNull(config.getInitialUnitPrice());
        assertNull(config.getCapitalEntryRatio());
    }

    @Test
    @DisplayName("cciIncomeConfigGet: 已配置返回字典值, 单价按分还原")
    void getShouldParseConfiguredValues() {
        DictRes dictRes = new DictRes();
        dictRes.setValue(fullConfigJson());
        when(dictDomain.dictVOByCode(CCI_INCOME_CONFIG_CODE)).thenReturn(dictRes);

        CciIncomeConfigVO config = configController.cciIncomeConfigGet().getData();

        assertEquals(1L, config.getInitialUnitPrice().getCent());
        assertEquals(0, config.getUserArrivalRatio().compareTo(new BigDecimal("100")));
        assertEquals(0, config.getVirtualCapitalEntryRatio().compareTo(new BigDecimal("80")));
        assertEquals(0, config.getWithdrawVirtualPoolRatio().compareTo(new BigDecimal("100")));
    }

    @Test
    @DisplayName("cciIncomeConfigGet: 字典 JSON 损坏返回空对象")
    void getWithBrokenJsonShouldReturnEmptyConfig() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("{invalid-json");
        when(dictDomain.dictVOByCode(CCI_INCOME_CONFIG_CODE)).thenReturn(dictRes);

        CciIncomeConfigVO config = configController.cciIncomeConfigGet().getData();

        assertNotNull(config);
        assertNull(config.getInitialUnitPrice());
        assertNull(config.getUserArrivalRatio());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 整体写入字典 1017, 单价写分, 不含池字段")
    void setShouldSaveToDictInCentAndWithoutPools() {
        configController.cciIncomeConfigSet(fullConfig());

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        assertEquals(CCI_INCOME_CONFIG_CODE, captor.getValue().getCode());
        JSONObject saved = JSONUtil.parseObj(captor.getValue().getValue());
        assertEquals(1L, saved.getLong("initialUnitPrice"));
        assertEquals(0, saved.getBigDecimal("virtualCapitalEntryRatio").compareTo(new BigDecimal("80")));
        assertFalse(saved.containsKey("capitalPool"));
        assertFalse(saved.containsKey("virtualPool"));
    }

    @Test
    @DisplayName("cciIncomeConfigSet→cciIncomeConfigGet 回环一致")
    void setThenGetShouldRoundTrip() {
        configController.cciIncomeConfigSet(fullConfig());

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        DictRes dictRes = new DictRes();
        dictRes.setValue(captor.getValue().getValue());
        when(dictDomain.dictVOByCode(CCI_INCOME_CONFIG_CODE)).thenReturn(dictRes);

        CciIncomeConfigVO result = configController.cciIncomeConfigGet().getData();

        assertEquals(1L, result.getInitialUnitPrice().getCent());
        assertEquals(0, result.getWithdrawFeeRatio().compareTo(new BigDecimal("100")));
        assertEquals(0, result.getVirtualCapitalEntryRatio().compareTo(new BigDecimal("80")));
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 任一字段缺失被拒")
    void setMissingFieldShouldReject() {
        List<Consumer<CciIncomeConfigVO>> clearers = List.of(
                config -> config.setInitialUnitPrice(null),
                config -> config.setUserArrivalRatio(null),
                config -> config.setCapitalEntryRatio(null),
                config -> config.setVirtualCapitalEntryRatio(null),
                config -> config.setWithdrawFeeRatio(null),
                config -> config.setWithdrawCapitalPoolRatio(null),
                config -> config.setWithdrawVirtualPoolRatio(null));
        for (Consumer<CciIncomeConfigVO> clearer : clearers) {
            CciIncomeConfigVO config = fullConfig();
            clearer.accept(config);

            assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(config));
        }
        verify(dictDomain, never()).dictSave(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: B1 0 / 提现比例 100 边界允许, A1/B2 最小正数允许")
    void setBoundaryValuesShouldSave() {
        CciIncomeConfigVO config = fullConfig();
        config.setInitialUnitPrice(Money.ZERO);
        config.setUserArrivalRatio(new BigDecimal("0.01"));
        config.setCapitalEntryRatio(BigDecimal.ZERO);
        config.setVirtualCapitalEntryRatio(new BigDecimal("0.01"));
        config.setWithdrawFeeRatio(new BigDecimal("100"));

        configController.cciIncomeConfigSet(config);

        verify(dictDomain).dictSave(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: A1 或 B2 为 0 被拒")
    void setZeroArrivalOrVirtualRatioShouldReject() {
        CciIncomeConfigVO zeroArrival = fullConfig();
        zeroArrival.setUserArrivalRatio(BigDecimal.ZERO);
        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(zeroArrival));

        CciIncomeConfigVO zeroVirtual = fullConfig();
        zeroVirtual.setVirtualCapitalEntryRatio(BigDecimal.ZERO);
        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(zeroVirtual));

        verify(dictDomain, never()).dictSave(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 比例越界被拒")
    void setRatioOutOfRangeShouldReject() {
        CciIncomeConfigVO below = fullConfig();
        below.setUserArrivalRatio(new BigDecimal("-1"));
        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(below));

        CciIncomeConfigVO above = fullConfig();
        above.setWithdrawFeeRatio(new BigDecimal("101"));
        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(above));

        verify(dictDomain, never()).dictSave(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 单价为负被拒")
    void setNegativePriceShouldReject() {
        CciIncomeConfigVO config = fullConfig();
        config.setInitialUnitPrice(Money.of(-1L));

        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(config));

        verify(dictDomain, never()).dictSave(any());
    }
}
