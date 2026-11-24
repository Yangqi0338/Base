package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.ChannelPageRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.market.model.dto.market.ChannelDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code ChannelApi} 实现
 *
 * @author KC
 */
@Component("marketChannelApi")
public class ChannelApiImpl implements ChannelApi {

    @RpcReference
    private ChannelFacade channelFacade;

    @Override
    public Page<ChannelDTO> channelPage(MarketRelationQuery query) {
        ChannelRpcQuery rpcQuery = new ChannelRpcQuery();
        rpcQuery.reset(query);
        rpcQuery.setIdList(query.getTargetIdList());
        rpcQuery.setChannelName(query.getUserName());

        ChannelPageRpcVO channelPage = channelFacade.channelPage(rpcQuery);
        Page<ChannelDTO> page = new Page<>(query.getPageNo(), query.getPageSize(), channelPage == null ? 0L : channelPage.getTotal());
        if (channelPage != null && CollUtil.isNotEmpty(channelPage.getRecords())) {
            page.setRecords(TransferUtils.transfers(channelPage.getRecords(), ChannelDTO.class));
        }
        return page;
    }

}
