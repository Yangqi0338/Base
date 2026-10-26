package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.biz.account.domain.adapt.api.FinanceConfigApi;
import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * {@code FinanceConfigApi} 默认兜底实现
 *
 * @author KC
 */
@Component
public class FinanceConfigApiImpl implements FinanceConfigApi {

    @RpcReference
    private AccountConfigFacade purseConfigFacade;

    @Override
    public void saveChannelChargeConfig(ChargeConfigChannelReq req) {
        purseConfigFacade.saveChannelChargeConfig(req);
    }

    @Override
    public ChannelNowServiceFeeRes queryChannelNowServiceFee(Long channelId) {
        ChannelConfigRes channelConfigRes = purseConfigFacade.queryChannelConfig(ChannelConfigRpcQuery.of(channelId));
        return new ChannelNowServiceFeeRes(channelId, channelConfigRes.getPlatformNowValue());
    }
}
