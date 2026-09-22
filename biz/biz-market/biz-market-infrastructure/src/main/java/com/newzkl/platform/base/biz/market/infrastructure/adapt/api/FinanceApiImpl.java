package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PalletScopeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 财务配置出站端口实现（调用 biz-finance 域）
 *
 * @author KC
 */
@Slf4j
@Component
public class FinanceApiImpl implements FinanceApi {

    @RpcReference
    private AccountConfigFacade accountConfigFacade;

    @Override
    public PalletScopeEnum.Scope getPalletScope(Long channelId) {
        if (channelId == null) {
            return PalletScopeEnum.Scope.ALL_PLATFORM;
        }
        ChannelConfigRes config = accountConfigFacade.queryChannelConfig(channelId);
        if (config == null || config.getPalletScope() == null) {
            return PalletScopeEnum.Scope.ALL_PLATFORM;
        }
        return config.getPalletScope();
    }
}
