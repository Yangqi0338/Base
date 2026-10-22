package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;

import java.util.List;
import java.util.Map;

/**
 * 渠道域跨服务出站端口 (outbound port)
 *
 * <p>迁移: 原直连 {@code com.zkl.scm.user.rpc.facade.IChannelFacade}。</p>
 *
 * @author KC
 */
public interface ChannelApi {

    CommonEnum.YesOrNo getStorePermission(Long accountId);

    ChannelConfigVO getConfig();

    /**
     * 批量查询渠道商名称
     *
     * @param channelIdList 渠道商ID列表
     * @return 渠道商ID -> 名称, 查不到的键不在结果中
     */
    Map<Long, String> channelNameMap(List<Long> channelIdList);
}
