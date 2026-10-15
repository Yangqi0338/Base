package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

@Component("accountChannelApi")
public class ChannelApiImpl implements ChannelApi {
    @RpcReference
    private ChannelFacade channelFacade;


    @Override
    public ChannelBaseVO channelBase(Long channelId) {
        return channelFacade.channelBase(ChannelBaseRpcQuery.of(channelId));
    }
}
