package com.newzkl.platform.base.biz.order.domain.adapt.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 市场关系出站端口
 *
 * <p>订单侧需要知道商品归属哪些市场时经本端口取数: 归属只有业务域知道, 由基础设施层实现端口并转调市场域 facade</p>
 */
public interface MarketApi {

    /**
     * 按商品批量反查归属市场主键
     *
     * @param spuIds 商品(SPU)主键集合(为空返回空 Map)
     * @return 商品主键 → 归属市场主键列表; 无归属的商品不出现在 Map 中, 永不为 null
     */
    Map<Long, List<Long>> queryMarketIdsBySpuIds(Collection<Long> spuIds);
}