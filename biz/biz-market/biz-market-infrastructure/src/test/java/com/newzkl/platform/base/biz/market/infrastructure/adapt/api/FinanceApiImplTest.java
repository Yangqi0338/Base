package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FinanceApiImplTest {

    @Test
    void savePalletScopeOnlyChangesSelectionDimension() {
        FinanceApiImpl api = new FinanceApiImpl();
        AccountConfigFacade facade = mock(AccountConfigFacade.class);
        ReflectionTestUtils.setField(api, "accountConfigFacade", facade);

        api.savePalletScope(100L, ChannelEnum.PalletScope.BIND_MARKET);

        ArgumentCaptor<ChargeConfigChannelReq> captor = ArgumentCaptor.forClass(ChargeConfigChannelReq.class);
        verify(facade).saveChannelChargeConfig(captor.capture());
        assertEquals(100L, captor.getValue().getChannelId());
        assertEquals(ChannelEnum.PalletScope.BIND_MARKET, captor.getValue().getPalletScope());
        assertNull(captor.getValue().getPlatformConfig());
    }
}
