package com.newzkl.platform.base.biz.market.domain.relation.impl;

import com.newzkl.platform.base.biz.market.facade.AuthorizedMarketPolicy;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    private GoodsRelationDomainImpl domain(boolean tenant) {
        var domain = new GoodsRelationDomainImpl(goodsRelationRepository, marketDomain, storeGoodsApi, financeApi, goodsApi);
        domain.setTenantChannelPolicy(id -> tenant);
        return domain;
    }

    private GoodsRelationDomainImpl localDomain() {
        return new GoodsRelationDomainImpl(goodsRelationRepository, marketDomain, storeGoodsApi, financeApi, goodsApi);
    }

    @Test
    void internalPlatformRequiresReviewBeforePagingAndDistribution() {
        when(financeApi.getPalletScope(any())).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        when(goodsApi.spuSalePage(any())).thenReturn(new Page<>());
        var domain = domain(false);
        var query = new MarketGoodsQuery();
        query.setPlatformAuditFlag(CommonEnum.YesOrNo.NO);
        domain.channelQuerySelectGoodsList(query);
        assertEquals(CommonEnum.YesOrNo.YES, query.getPlatformAuditFlag());
        when(goodsApi.platformAuditedSpuIds(List.of(10L, 20L))).thenReturn(Set.of(20L));
        assertEquals(List.of(20L), domain.filterSelectionScope(1L, List.of(10L, 20L)).getSpuIds());
        when(goodsApi.platformAuditedSpuIds(List.of(10L))).thenReturn(Set.of());
        assertNull(domain.queryGoodsDistribution(1L, 10L));
        org.mockito.Mockito.verify(goodsApi, org.mockito.Mockito.never()).spuListByIds(any());
    }

    @Test
    void authorizedMarketRejectsAuditedGoodsWithoutPricingBeforeWriting() {
        var req = new SaveGoodsRelationReq();
        req.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        req.setGoodsIds(List.of(10L, 20L));
        req.setMarketId(200L);
        var market = new MarketRes();
        market.setMarketType(MarketEnum.MarketTypeEnum.AUTHORIZED);
        when(marketDomain.queryMarket(200L)).thenReturn(market);
        var domain = this.domain(false);
        assertThrows(BusinessException.class, () -> domain.saveGoodsRelation(req));
        var policy = org.mockito.Mockito.mock(AuthorizedMarketPolicy.class);
        domain.setAuthorizedMarketPolicy(policy);
        org.mockito.Mockito.doThrow(BusinessException.class).doNothing().when(policy).validateAdmission(req.getGoodsIds());
        assertThrows(BusinessException.class, () -> domain.saveGoodsRelation(req));
        org.mockito.Mockito.verifyNoInteractions(goodsRelationRepository);
        assertEquals(req.getGoodsIds(), domain.saveGoodsRelation(req));
    }

    @Test
    void generalMarketRejectsWholeUnreviewedBatchOnlyOnPlatform() {
        var req = new SaveGoodsRelationReq();
        req.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        req.setGoodsIds(List.of(10L, 20L));
        req.setMarketId(200L);
        var market = new MarketRes();
        market.setMarketType(MarketEnum.MarketTypeEnum.GENERAL);
        when(marketDomain.queryMarket(200L)).thenReturn(market);
        when(goodsApi.platformAuditedSpuIds(req.getGoodsIds())).thenReturn(Set.of(10L));
        assertThrows(BusinessException.class, () -> domain(false).saveGoodsRelation(req));
        org.mockito.Mockito.verifyNoInteractions(goodsRelationRepository);
        assertEquals(req.getGoodsIds(), localDomain().saveGoodsRelation(req));
    }

    @Test
    void allPlatformPagesLocalSpusWithoutMarketOrReview() {
        when(financeApi.getPalletScope(any())).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        when(goodsApi.spuSalePage(any())).thenReturn(new Page<ApiSpuVO>());
        var domain = localDomain();
        var query = new MarketGoodsQuery();
        query.setPlatformAuditFlag(CommonEnum.YesOrNo.YES);
        domain.channelQuerySelectGoodsList(query);
        verify(goodsApi).spuSalePage(query);
        assertNull(query.getPlatformAuditFlag());
        assertNull(query.getGoodIds());
        assertEquals(List.of(10L), domain.filterSelectionScope(1L, List.of(10L, 10L)).getSpuIds());
        org.mockito.Mockito.verifyNoInteractions(marketDomain, goodsRelationRepository);
    }

    @Test
    void internalDistributionDoesNotRequireMarketId() {
        when(financeApi.getPalletScope(1L)).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(10L);
        when(goodsApi.spuListByIds(List.of(10L))).thenReturn(List.of(spu));
        var result = localDomain().queryGoodsDistribution(1L, 10L);
        assertEquals(spu, result.getSpu());
        assertNull(result.getMarketId());
        org.mockito.Mockito.verifyNoInteractions(marketDomain, goodsRelationRepository);
    }

    @Test
    void boundMarketOnlyUsesGeneralWithoutPlatformReview() {
        when(financeApi.getPalletScope(any())).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        BindMarketVO market = new BindMarketVO();
        market.setMarketId(200L);
        market.setMarketType(MarketEnum.MarketTypeEnum.GENERAL);
        when(marketDomain.queryBindMarket(any())).thenReturn(List.of(market));
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any())).thenReturn(List.of(relation(200L, 20L)));
        when(goodsApi.spuSalePage(any())).thenReturn(new Page<>());
        var domain = localDomain();
        var query = new MarketGoodsQuery();
        domain.channelQuerySelectGoodsList(query);
        assertEquals(List.of(20L), query.getGoodIds());
        assertEquals(List.of(20L), domain.filterSelectionScope(1L, List.of(10L, 20L)).getSpuIds());
        var platform = domain(false);
        platform.channelQuerySelectGoodsList(query);
        assertEquals(CommonEnum.YesOrNo.YES, query.getPlatformAuditFlag());
        assertEquals(List.of(), platform.filterSelectionScope(1L, List.of(20L)).getSpuIds());
        assertNull(platform.queryGoodsDistribution(1L, 20L));
        query.setMarketId(888L);
        assertEquals(0, domain.channelQuerySelectGoodsList(query).getTotal());
    }

    @Test
    void tenantCannotUseInternalScopeAndInternalCannotUseTenantScope() {
        when(financeApi.getPalletScope(1L)).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM,
                ChannelEnum.PalletScope.BIND_ALL_MARKET);
        assertEquals(List.of(), domain(true).filterSelectionScope(1L, List.of(77L)).getSpuIds());
        assertEquals(List.of(), domain(false).filterSelectionScope(1L, List.of(77L)).getSpuIds());
    }

    @Test
    void tenantNeedsExclusiveMarketAndCannotPickArbitraryIds() {
        when(financeApi.getPalletScope(1L)).thenReturn(ChannelEnum.PalletScope.BIND_EXCLUSIVE_MARKET);
        when(marketDomain.queryExclusiveMarketId(1L)).thenReturn(100L);
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any())).thenReturn(List.of(relation(100L, 10L)));
        assertEquals(List.of(10L), domain(true).filterSelectionScope(1L, List.of(77L, 10L)).getSpuIds());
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
        when(marketDomain.queryExclusiveMarketId(2L)).thenReturn(102L);
        when(marketDomain.queryExclusiveMarketId(3L)).thenReturn(null);
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any())).thenAnswer(invocation -> {
            var q = invocation.getArgument(0, com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery.class);
            return q.getMarketIdList().contains(102L) ? List.of() : List.of(relation(q.getMarketIdList().getFirst(), 10L));
        });
        when(financeApi.getPalletScope(2L)).thenReturn(ChannelEnum.PalletScope.BIND_ALL_MARKET);
        BindMarketVO market = new BindMarketVO();
        market.setMarketId(200L);
        market.setMarketType(MarketEnum.MarketTypeEnum.AUTHORIZED);
        when(marketDomain.queryBindMarket(any())).thenReturn(List.of(market));
        when(goodsApi.platformAuditedSpuIds(List.of(10L))).thenReturn(Set.of(10L), Set.of());
        var domain = domain(true);
        assertEquals(List.of(1L, 2L), domain.channelIdListBySpuId(10L));
        assertEquals(List.of(1L), domain.channelIdListBySpuId(10L));
        assertEquals(List.of(1L, 2L, 4L), domain.downstreamForRemoval(10L));
    }
}
