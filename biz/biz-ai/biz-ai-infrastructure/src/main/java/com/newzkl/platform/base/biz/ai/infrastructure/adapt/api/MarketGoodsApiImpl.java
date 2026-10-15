package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.MarketGoodsApi;
import com.newzkl.platform.base.biz.ai.model.goods.ChannelGoodsRecord;
import com.newzkl.platform.base.biz.ai.model.selection.SelectionScope;
import com.newzkl.platform.base.biz.market.facade.GoodsRelationFacade;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRecordRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.ListedRecordRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.ChannelSelectionScopeVO;
import com.newzkl.platform.base.biz.market.facade.model.SelectionScopeRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 市场商品能力端口实现（跨域调用 biz-market 选品关系与铺货两份契约，唯一触碰市场域 facade 的位置）
 *
 * @author Reach
 */
@Component
public class MarketGoodsApiImpl implements MarketGoodsApi {

    @RpcReference
    private GoodsRelationFacade goodsRelationFacade;

    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    @Override
    public SelectionScope filterBySelectionScope(Long channelId, List<Long> candidateSpuIds) {
        if (CollUtil.isEmpty(candidateSpuIds)) {
            return new SelectionScope(null, List.of());
        }
        ChannelSelectionScopeVO vo = goodsRelationFacade.filterSelectionScope(SelectionScopeRpcQuery.of(channelId, candidateSpuIds));
        return new SelectionScope(vo.getPalletScope(), vo.getSpuIds() != null ? vo.getSpuIds() : List.of());
    }

    @Override
    public List<ChannelGoodsRecord> listListedRecords(List<Long> spuIds, Integer limit) {
        if (CollUtil.isEmpty(spuIds)) {
            return new ArrayList<>();
        }
        List<ChannelGoodsRecordRpcVO> recordList = storeGoodsFacade.listListedRecords(ListedRecordRpcQuery.of(spuIds, limit));
        if (CollUtil.isEmpty(recordList)) {
            return new ArrayList<>();
        }
        List<ChannelGoodsRecord> result = new ArrayList<>(recordList.size());
        for (ChannelGoodsRecordRpcVO vo : recordList) {
            result.add(new ChannelGoodsRecord(vo.getId(), vo.getSpuId(), vo.getChannelId(),
                    vo.getStoreId(), vo.getSellPrice().getCent()));
        }
        return result;
    }
}