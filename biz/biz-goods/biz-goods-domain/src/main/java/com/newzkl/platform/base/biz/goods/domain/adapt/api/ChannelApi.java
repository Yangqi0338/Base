package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import java.util.List;
import java.util.Map;

/**
 * 渠道域出站端口 (biz-goods → biz-account)
 *
 * <p>按 biz 间调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 以 {@code @RpcReference} 调对端 {@code ChannelFacade}, 单体/微服务可切换</p>
 */
public interface ChannelApi {

    /**
     * 批量查询渠道商名称
     *
     * @param channelIdList 渠道商ID列表
     * @return 渠道商ID → 名称, 查不到的键不在结果中
     */
    Map<Long, String> channelNameMap(List<Long> channelIdList);
}
