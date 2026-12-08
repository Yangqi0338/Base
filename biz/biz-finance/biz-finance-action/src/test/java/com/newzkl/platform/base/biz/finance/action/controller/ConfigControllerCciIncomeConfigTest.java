package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * <p>查询经字典出站端口原样返回; 保存校验 7 字段必填、A1/B2 为 (0,100]、其余比例为 0-100、初始单价非负,
 * 校验失败不调用端口</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI入账逻辑配置接口")
class ConfigControllerCciIncomeConfigTest {

    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private CciIncomeDomain cciIncomeDomain;
    @Mock
    private DictApi dictApi;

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

    @Test
    @DisplayName("cciIncomeConfigGet: 端口返回空配置时原样返回空对象")
    void getShouldReturnEmptyConfigFromPort() {
        when(dictApi.queryCciIncomeConfig()).thenReturn(new CciIncomeConfigVO());

        CciIncomeConfigVO config = configController.cciIncomeConfigGet().getData();

        assertNotNull(config);
        assertNull(config.getInitialUnitPrice());
        assertNull(config.getUserArrivalRatio());
        assertNull(config.getWithdrawVirtualPoolRatio());
    }

    @Test
    @DisplayName("cciIncomeConfigGet: 端口返回已配置值时原样返回")
    void getShouldReturnConfiguredConfigFromPort() {
        when(dictApi.queryCciIncomeConfig()).thenReturn(fullConfig());

        CciIncomeConfigVO config = configController.cciIncomeConfigGet().getData();

        assertEquals(1L, config.getInitialUnitPrice().getCent());
        assertEquals(0, config.getUserArrivalRatio().compareTo(new BigDecimal("100")));
        assertEquals(0, config.getVirtualCapitalEntryRatio().compareTo(new BigDecimal("80")));
        assertEquals(0, config.getWithdrawVirtualPoolRatio().compareTo(new BigDecimal("100")));
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 合法配置调用端口保存一次")
    void setShouldSaveThroughPortOnce() {
        CciIncomeConfigVO config = fullConfig();

        configController.cciIncomeConfigSet(config);

        ArgumentCaptor<CciIncomeConfigVO> captor = ArgumentCaptor.forClass(CciIncomeConfigVO.class);
        verify(dictApi).saveCciIncomeConfig(captor.capture());
        assertEquals(1L, captor.getValue().getInitialUnitPrice().getCent());
        assertEquals(0, captor.getValue().getVirtualCapitalEntryRatio().compareTo(new BigDecimal("80")));
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 任一字段缺失被拒且不调用端口")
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
        verify(dictApi, never()).saveCciIncomeConfig(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 单价 0、B1 0、提现比例 100 边界允许, A1/B2 最小正数允许")
    void setBoundaryValuesShouldSave() {
        CciIncomeConfigVO config = fullConfig();
        config.setInitialUnitPrice(Money.ZERO);
        config.setUserArrivalRatio(new BigDecimal("0.01"));
        config.setCapitalEntryRatio(BigDecimal.ZERO);
        config.setVirtualCapitalEntryRatio(new BigDecimal("0.01"));
        config.setWithdrawFeeRatio(new BigDecimal("100"));

        configController.cciIncomeConfigSet(config);

        verify(dictApi).saveCciIncomeConfig(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: A1 或 B2 为 0 被拒且不调用端口")
    void setZeroArrivalOrVirtualRatioShouldReject() {
        CciIncomeConfigVO zeroArrival = fullConfig();
        zeroArrival.setUserArrivalRatio(BigDecimal.ZERO);
        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(zeroArrival));

        CciIncomeConfigVO zeroVirtual = fullConfig();
        zeroVirtual.setVirtualCapitalEntryRatio(BigDecimal.ZERO);
        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(zeroVirtual));

        verify(dictApi, never()).saveCciIncomeConfig(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 比例越界被拒且不调用端口")
    void setRatioOutOfRangeShouldReject() {
        CciIncomeConfigVO below = fullConfig();
        below.setUserArrivalRatio(new BigDecimal("-1"));
        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(below));

        CciIncomeConfigVO above = fullConfig();
        above.setWithdrawFeeRatio(new BigDecimal("101"));
        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(above));

        verify(dictApi, never()).saveCciIncomeConfig(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 单价为负被拒且不调用端口")
    void setNegativePriceShouldReject() {
        CciIncomeConfigVO config = fullConfig();
        config.setInitialUnitPrice(Money.of(-1L));

        assertThrows(BusinessException.class, () -> configController.cciIncomeConfigSet(config));

        verify(dictApi, never()).saveCciIncomeConfig(any());
    }

    @Test
    @DisplayName("cciIncomeConfigSet: 仅 admin/channel/mmtChannel 端可访问")
    void setShouldLimitToAllowedClients() throws NoSuchMethodException {
        Method set = ConfigController.class.getMethod("cciIncomeConfigSet", CciIncomeConfigVO.class);

        RoleLimit limit = set.getAnnotation(RoleLimit.class);

        assertNotNull(limit, "cciIncomeConfigSet 必须声明 @RoleLimit");
        assertArrayEquals(new AccountEnum.Client[]{
                AccountEnum.Client.ADMIN, AccountEnum.Client.CHANNEL, AccountEnum.Client.MMT_CHANNEL
        }, limit.client());
    }

    @Test
    @DisplayName("cciIncomeConfigGet: 不限客户端")
    void getShouldNotLimitClients() throws NoSuchMethodException {
        Method get = ConfigController.class.getMethod("cciIncomeConfigGet");

        assertNull(get.getAnnotation(RoleLimit.class));
    }
}
