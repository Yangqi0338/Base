package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.ChannelSelectionScopeVO;

import java.util.List;

/**
 * 商品关系域对外契约（inbound provider）
 *
 * @author KC
 */
public interface GoodsRelationFacade {

    /**
     * 按渠道商选品范围回筛候选商品（一次返回范围标记与可选子集，避免调用方两次取数口径漂移）
     *
     * @param channelId 渠道商账号 ID
     * @param spuIds 候选商品 ID 列表
     * @return 范围标记 + 候选中属于选品范围的商品 ID 子集（ALL_PLATFORM 时商品集等同入参）
     */
    ChannelSelectionScopeVO filterSelectionScope(Long channelId, List<Long> spuIds);
}
