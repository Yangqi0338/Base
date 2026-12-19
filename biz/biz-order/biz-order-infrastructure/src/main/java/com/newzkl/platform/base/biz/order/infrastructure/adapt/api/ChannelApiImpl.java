package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.ChannelOutVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRpcQuery;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.model.dto.ChannelDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component("orderChannelApi")
public class ChannelApiImpl implements ChannelApi {

    @RpcReference
    private ChannelFacade channelFacade;

    @RpcReference
    private AccountConfigFacade accountFinanceConfigFacade;

    @Override
    public List<ChannelDTO> channelList(List<Long> idList, String channelName) {
        ChannelRpcQuery channelRpcQuery = new ChannelRpcQuery();
        channelRpcQuery.setChannelName(channelName);
        channelRpcQuery.setIdList(idList);
        channelRpcQuery.setState(ChannelEnum.State.OPEN);
        return TransferUtils.transfers(channelFacade.channelList(channelRpcQuery), ChannelDTO.class);
    }

    @Override
    public Map<Long, String> channelNameMap(List<Long> channelIdList) {
        List<Long> idList = channelIdList.stream().filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(idList)) {
            return Collections.emptyMap();
        }
        ChannelRpcQuery channelRpcQuery = new ChannelRpcQuery();
        channelRpcQuery.setIdList(idList);
        List<ChannelOutVO> channelList = channelFacade.channelList(channelRpcQuery);
        if (CollUtil.isEmpty(channelList)) {
            return Collections.emptyMap();
        }
        Map<Long, String> nameMap = new HashMap<>(channelList.size());
        for (ChannelOutVO channel : channelList) {
            nameMap.put(channel.getId(), channel.getName());
        }
        return nameMap;
    }

    @Override
    public ChannelNowServiceFeeRes queryNowServiceFee(Long channelId) {
        ChannelConfigRes channelConfigRes = accountFinanceConfigFacade.queryChannelConfig(ChannelConfigRpcQuery.of(channelId));
        if (channelConfigRes == null) {
            return new ChannelNowServiceFeeRes(channelId, 0.10d);
        }
        // FIXME
        return new ChannelNowServiceFeeRes(channelId, channelConfigRes.getPlatformNowValue());
    }
}
