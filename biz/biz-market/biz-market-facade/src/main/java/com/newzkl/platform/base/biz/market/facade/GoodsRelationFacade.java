package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.ChannelSelectionScopeVO;
import com.newzkl.platform.base.biz.market.facade.model.SelectionScopeRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.SpuMarketRpcQuery;

import java.util.List;
import java.util.Map;

/**
 * 商品关系域对外契约（inbound provider）
 *
 * @author KC
 */
public interface GoodsRelationFacade {

    /**
     * 按渠道商选品范围回筛候选商品（一次返回范围标记与可选子集，避免调用方两次取数口径漂移）
     *
     * @param query 渠道商与候选商品 ID 列表
     * @return 范围标记 + 候选中属于选品范围的商品 ID 子集（ALL_PLATFORM 时商品集等同入参）
     */
    ChannelSelectionScopeVO filterSelectionScope(SelectionScopeRpcQuery query);

    /**
     * 按商品批量反查归属市场主键
     *
     * <p>一个商品可同时归属多个市场(跨市场重复计的口径基础), 故返回值为列表</p>
     *
     * @param query 商品(SPU)主键集合(必传, 为空直接返回空 Map, 不查全表)
     * @return 商品主键 → 归属市场主键列表; 无归属的商品不出现在 Map 中
     */
    Map<Long, List<Long>> queryMarketIdsBySpuIds(SpuMarketRpcQuery query);
}
