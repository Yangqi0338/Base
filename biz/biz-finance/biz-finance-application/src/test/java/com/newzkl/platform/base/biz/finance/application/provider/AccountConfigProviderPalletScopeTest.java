package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.biz.finance.domain.adapt.repository.ConfigChannelRepository;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigChannelVO;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AccountConfigProviderPalletScopeTest {

    @Test
    void scopeOnlyUpdateDoesNotOverwritePlatformFeeConfigWithNullLiteral() {
        ConfigChannelRepository repository = mock(ConfigChannelRepository.class);
        AccountConfigProvider provider = new AccountConfigProvider(repository);
        ChargeConfigChannelReq req = new ChargeConfigChannelReq();
        req.setChannelId(100L);
        req.setPalletScope(ChannelEnum.PalletScope.BIND_MARKET);

        provider.saveChannelChargeConfig(req);

        ArgumentCaptor<ConfigChannelVO> captor = ArgumentCaptor.forClass(ConfigChannelVO.class);
        verify(repository).saveChannelConfig(captor.capture());
        assertEquals(ChannelEnum.PalletScope.BIND_MARKET, captor.getValue().getPalletScope());
        assertNull(captor.getValue().getPlatformConfig());
    }
}
