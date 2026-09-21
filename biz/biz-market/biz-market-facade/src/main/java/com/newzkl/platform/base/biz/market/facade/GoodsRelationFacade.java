package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.ChannelSelectionScopeVO;

/**
 * 商品关系域对外契约（inbound provider）
 *
 * @author KC
 */
public interface GoodsRelationFacade {

    /**
     * 渠道商选品范围（范围标记与可选商品集原子返回，避免调用方两次取数口径漂移）
     *
     * @param channelId 渠道商账号 ID
     * @return 范围标记 + 绑定市场时可选商品 ID 并集
     */
    ChannelSelectionScopeVO channelSelectionScope(Long channelId);
}
