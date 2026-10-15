package com.newzkl.platform.base.biz.market.application;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.facade.GoodsRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.ChannelSelectionScopeVO;
import com.newzkl.platform.base.biz.market.facade.model.SelectionScopeRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.SpuMarketRpcQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.ChannelSelectionScopeDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 商品关系域对外契约实现（inbound provider）
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class GoodsRelationProvider implements GoodsRelationFacade {

    private final GoodsRelationDomain goodsRelationDomain;

    @Override
    public ChannelSelectionScopeVO filterSelectionScope(SelectionScopeRpcQuery query) {
        ChannelSelectionScopeDTO dto = goodsRelationDomain.filterSelectionScope(query.getChannelId(), query.getSpuIds());
        ChannelSelectionScopeVO vo = new ChannelSelectionScopeVO();
        vo.setPalletScope(dto.getPalletScope());
        vo.setSpuIds(dto.getSpuIds());
        return vo;
    }

    @Override
    public Map<Long, List<Long>> queryMarketIdsBySpuIds(SpuMarketRpcQuery rpcQuery) {
        Collection<Long> spuIds = rpcQuery.getSpuIds();
        Map<Long, List<Long>> spuMarketMap = new HashMap<>();
        if (CollUtil.isEmpty(spuIds)) {
            return spuMarketMap;
        }
        GoodsRelationQuery query = new GoodsRelationQuery();
        query.setGoodsIdList(new ArrayList<>(new LinkedHashSet<>(spuIds)));
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        List<MarketGoodsRelationDTO> relations = goodsRelationDomain.queryGoodsRelationListByDTO(query);
        if (CollUtil.isEmpty(relations)) {
            return spuMarketMap;
        }
        // 同一商品归属的市场去重(关系行理论唯一, 防御脏数据导致重复计数)
        Map<Long, LinkedHashSet<Long>> grouped = new HashMap<>();
        for (MarketGoodsRelationDTO relation : relations) {
            if (relation.getMarketId() == null || relation.getGoodsId() == null) {
                continue;
            }
            grouped.computeIfAbsent(relation.getGoodsId(), key -> new LinkedHashSet<>()).add(relation.getMarketId());
        }
        grouped.forEach((spuId, marketIds) -> spuMarketMap.put(spuId, new ArrayList<>(marketIds)));
        return spuMarketMap;
    }
}
