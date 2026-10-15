package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.facade.GoodsRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.SpuMarketRpcQuery;
import com.newzkl.platform.base.biz.order.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 市场关系出站端口实现
 *
 * <p>经市场域 {@link GoodsRelationFacade}(基础层实现) 反查商品归属市场。Base 单体现态下 facade 实现与本类同上下文,
 * 直接按接口注入; 拆服务时改为远程 consumer, 端口签名不变</p>
 *
 * @author KC
 */
@Slf4j
@Component("orderMarketApi")
public class MarketApiImpl implements MarketApi {

    @RpcReference
    private GoodsRelationFacade goodsRelationFacade;

    @Override
    public Map<Long, List<Long>> queryMarketIdsBySpuIds(Collection<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, List<Long>> marketIds = goodsRelationFacade.queryMarketIdsBySpuIds(SpuMarketRpcQuery.of(spuIds));
        return marketIds == null ? new HashMap<>() : marketIds;
    }
}