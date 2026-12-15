package com.newzkl.platform.base.biz.market.domain.relation.impl;

import java.util.Set;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsQuery;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 专属市场选品范围测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("专属市场选品范围")
class GoodsRelationDomainExclusiveMarketTest {

    @Mock
    private GoodsRelationRepository goodsRelationRepository;

    @Mock
    private MarketDomain marketDomain;

    @Mock
    private StoreGoodsApi storeGoodsApi;

    @Mock
    private FinanceApi financeApi;

    @Mock
    private GoodsApi goodsApi;

    @Test
    @DisplayName("ALL_PLATFORM 直接查专属市场且不要求平台审核标记")
    void allPlatformSelectionUsesExclusiveMarket() {
        when(financeApi.getPalletScope(any())).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        when(marketDomain.queryExclusiveMarketId(any())).thenReturn(100L);
        MarketGoodsRelationDTO relation = new MarketGoodsRelationDTO();
        relation.setGoodsId(10L);
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any())).thenReturn(List.of(relation));
        when(goodsApi.spuSalePage(any())).thenReturn(new Page<ApiSpuVO>());
        GoodsRelationDomainImpl domain = new GoodsRelationDomainImpl(
                goodsRelationRepository, marketDomain, storeGoodsApi, financeApi, goodsApi);

        domain.channelQuerySelectGoodsList(new MarketGoodsQuery());

        ArgumentCaptor<MarketGoodsQuery> captor = ArgumentCaptor.forClass(MarketGoodsQuery.class);
        verify(goodsApi).spuSalePage(captor.capture());
        assertNull(captor.getValue().getPlatformAuditFlag());
        assertEquals(List.of(10L), captor.getValue().getGoodIds());
    }

    @Test
    @DisplayName("绑定普通市场仅纳入复审通过商品，并保留自有未复审商品")
    void boundScopeIncludesExclusiveAndApprovedGeneralOnly() {
        when(financeApi.getPalletScope(any())).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        when(marketDomain.queryExclusiveMarketId(any())).thenReturn(100L);
        BindMarketVO market = new BindMarketVO();
        market.setMarketId(200L);
        market.setMarketType("GENERAL");
        when(marketDomain.queryBindMarket(any())).thenReturn(List.of(market));
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any())).thenAnswer(invocation -> {
            var q = invocation.getArgument(0, com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery.class);
            return q.getMarketIdList().contains(100L) ? List.of(relation(100L, 10L))
                    : List.of(relation(200L, 20L), relation(200L, 30L));
        });
        when(goodsApi.platformAuditedSpuIds(List.of(20L, 30L))).thenReturn(Set.of(20L));
        when(goodsApi.spuSalePage(any())).thenReturn(new Page<>());
        var domain = new GoodsRelationDomainImpl(goodsRelationRepository, marketDomain, storeGoodsApi, financeApi, goodsApi);
        var query = new MarketGoodsQuery();
        domain.channelQuerySelectGoodsList(query);
        assertEquals(List.of(10L, 20L), query.getGoodIds());
        assertNull(query.getPlatformAuditFlag());
        assertEquals(List.of(10L, 20L), domain.filterSelectionScope(1L, List.of(10L, 20L, 30L)).getSpuIds());
    }

    @Test
    void exclusiveScopeCannotSelectAnArbitraryId() {
        when(financeApi.getPalletScope(1L)).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        var domain = new GoodsRelationDomainImpl(goodsRelationRepository, marketDomain, storeGoodsApi, financeApi, goodsApi);
        assertEquals(List.of(), domain.filterSelectionScope(1L, List.of(77L)).getSpuIds());
    }

    private MarketGoodsRelationDTO relation(Long marketId, Long goodsId) {
        var relation = new MarketGoodsRelationDTO();
        relation.setMarketId(marketId);
        relation.setGoodsId(goodsId);
        return relation;
    }

    @Test
    void notifyOwnerAndOnlyAuthorizedSelectedChannelsButDownAllSelected() {
        when(goodsRelationRepository.channelIdListBySpuId(10L)).thenReturn(List.of(1L, 2L, 3L));
        when(storeGoodsApi.selectedChannelIds(10L)).thenReturn(List.of(2L, 4L));
        when(marketDomain.queryExclusiveMarketId(1L)).thenReturn(100L);
        when(marketDomain.queryExclusiveMarketId(2L)).thenReturn(null);
        when(marketDomain.queryExclusiveMarketId(3L)).thenReturn(null);
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any())).thenAnswer(invocation -> {
            var q = invocation.getArgument(0, com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery.class);
            return List.of(relation(q.getMarketIdList().getFirst(), 10L));
        });
        when(financeApi.getPalletScope(2L)).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        BindMarketVO market = new BindMarketVO();
        market.setMarketId(200L);
        market.setMarketType("GENERAL");
        when(marketDomain.queryBindMarket(any())).thenReturn(List.of(market));
        when(goodsApi.platformAuditedSpuIds(List.of(10L))).thenReturn(Set.of(10L), Set.of());
        var domain = new GoodsRelationDomainImpl(goodsRelationRepository, marketDomain, storeGoodsApi, financeApi, goodsApi);
        assertEquals(List.of(1L, 2L), domain.channelIdListBySpuId(10L));
        assertEquals(List.of(1L), domain.channelIdListBySpuId(10L));
        assertEquals(List.of(1L, 2L, 4L), domain.downstreamForRemoval(10L));
    }
}
