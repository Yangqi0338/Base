package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.ChannelPageRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.market.model.dto.market.ChannelDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code ChannelApi} 实现
 *
 * <p>出站取数走 account 域 {@code ChannelFacade} 契约。base 单体现为同进程 provider,
 * 拆服务时只需换 {@code @RpcReference} 的解析策略, 端口契约不变。</p>
 *
 * @author KC
 */
@Component("marketChannelApi")
public class ChannelApiImpl implements ChannelApi {

    @RpcReference
    private ChannelFacade channelFacade;

    @Override
    public Page<ChannelDTO> channelPage(List<Long> idList, String search, Integer pageNo, Integer pageSize) {
        ChannelRpcQuery query = new ChannelRpcQuery();
        query.setIdList(idList);
        query.setChannelName(search);
        query.setPageNo(pageNo);
        query.setPageSize(pageSize);

        ChannelPageRpcVO channelPage = channelFacade.channelPage(query);
        Page<ChannelDTO> page = new Page<>(pageNo, pageSize, channelPage == null ? 0L : channelPage.getTotal());
        if (channelPage != null && CollUtil.isNotEmpty(channelPage.getRecords())) {
            page.setRecords(TransferUtils.transfers(channelPage.getRecords(), ChannelDTO.class));
        }
        return page;
    }

}
