package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 财务配置出站端口实现（调用 biz-finance 域）
 *
 * @author KC
 */
@Slf4j
@Component("marketFinanceApi")
public class FinanceApiImpl implements FinanceApi {

    @RpcReference
    private AccountConfigFacade accountConfigFacade;

    @Override
    public ChannelEnum.PalletScope getPalletScope(Long channelId) {
        if (channelId == null) {
            return ChannelEnum.PalletScope.ALL_PLATFORM;
        }
        ChannelConfigRes config = accountConfigFacade.queryChannelConfig(ChannelConfigRpcQuery.of(channelId));
        if (config == null || config.getPalletScope() == null) {
            return ChannelEnum.PalletScope.ALL_PLATFORM;
        }
        return config.getPalletScope();
    }

    @Override
    public void savePalletScope(Long channelId, ChannelEnum.PalletScope palletScope) {
        ChargeConfigChannelReq req = new ChargeConfigChannelReq();
        req.setChannelId(channelId);
        req.setPalletScope(palletScope);
        accountConfigFacade.saveChannelChargeConfig(req);
    }
}
