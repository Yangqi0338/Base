package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRpcQuery;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum.PalletScope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FinanceApiImplTest {

    private final FinanceApiImpl api = new FinanceApiImpl();
    private final AccountConfigFacade facade = mock(AccountConfigFacade.class);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(api, "accountConfigFacade", facade);
    }

    @ParameterizedTest
    @EnumSource(PalletScope.class)
    void readsConfiguredScopeForTargetChannel(PalletScope scope) {
        ChannelConfigRes config = new ChannelConfigRes();
        config.setPalletScope(scope);
        when(facade.queryChannelConfig(ChannelConfigRpcQuery.of(100L))).thenReturn(config);

        assertEquals(scope, api.getPalletScope(100L));
    }

    @Test
    void missingChannelDefaultsToAllPlatformWithoutQuery() {
        assertEquals(PalletScope.ALL_PLATFORM, api.getPalletScope(null));
        verifyNoInteractions(facade);
    }

    @Test
    void missingConfigOrScopeDefaultsToAllPlatform() {
        when(facade.queryChannelConfig(ChannelConfigRpcQuery.of(101L))).thenReturn(new ChannelConfigRes());

        assertEquals(PalletScope.ALL_PLATFORM, api.getPalletScope(100L));
        assertEquals(PalletScope.ALL_PLATFORM, api.getPalletScope(101L));
    }
}
