package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.ChannelOutVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelRpcQuery;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * {@code ChannelApi} 的跨域实现
 *
 * <p>经 {@link ChannelFacade} 调 biz-account 渠道能力。Base 当前为单体, facade 实现与本类
 * 同上下文, 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动</p>
 */
@Slf4j
@Component("goodsChannelApi")
public class ChannelApiImpl implements ChannelApi {

    @RpcReference
    private ChannelFacade channelFacade;

    @Override
    public Map<Long, String> channelNameMap(List<Long> channelIdList) {
        // 过滤 null 元素, 避免空ID进 IN 查询 (历史数据可能存在空渠道商ID)
        List<Long> idList = channelIdList.stream().filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(idList)) {
            return Collections.emptyMap();
        }
        ChannelRpcQuery query = new ChannelRpcQuery();
        query.setIdList(idList);
        List<ChannelOutVO> channelList = channelFacade.channelList(query);
        if (CollUtil.isEmpty(channelList)) {
            log.debug("[goods][channel] 渠道名称批量查询无结果 channelCount={}", idList.size());
            return Collections.emptyMap();
        }
        Map<Long, String> nameMap = new HashMap<>(channelList.size());
        for (ChannelOutVO channel : channelList) {
            nameMap.put(channel.getId(), channel.getName());
        }
        return nameMap;
    }
}
