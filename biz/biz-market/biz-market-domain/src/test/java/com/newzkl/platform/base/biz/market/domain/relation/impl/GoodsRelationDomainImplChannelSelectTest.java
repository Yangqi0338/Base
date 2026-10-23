package com.newzkl.platform.base.biz.market.domain.relation.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsPageQuery;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 渠道商选品候选列表领域行为测试 (96 选品范围修复)
 *
 * <p>覆盖项:</p>
 * <ul>
 *   <li>F1: {@code BIND_MARKET} 空候选必须短路成空分页, 不得退化为全平台</li>
 *   <li>F2: 绑定市场关系表取全集(不分页), 分页只作用于最终 SPU 查询</li>
 *   <li>F4: 分类 / 销售价区间(元→分) 透传; 全平台分支忽略 {@code marketId}</li>
 *   <li>F5: 排序方案码补默认方向(供货价低=升序)</li>
 * </ul>
 *
 * @author KC
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("渠道商选品候选-96 选品范围修复")
class GoodsRelationDomainImplChannelSelectTest {

    /**
     * 渠道商账号ID
     */
    private static final Long CHANNEL_ID = 3001L;

    /**
     * 已绑定市场ID
     */
    private static final Long BOUND_MARKET_ID = 7001L;

    /**
     * 未绑定市场ID(越界场景)
     */
    private static final Long OTHER_MARKET_ID = 7002L;

    /**
     * 请求页码
     */
    private static final Integer REQ_PAGE_NO = 2;

    /**
     * 请求页大小
     */
    private static final Integer REQ_PAGE_SIZE = 12;

    @Mock
    private GoodsRelationRepository goodsRelationRepository;

    @Mock
    private MarketRepository marketRepository;

    @Mock
    private StoreGoodsApi storeGoodsApi;

    @Mock
    private FinanceApi financeApi;

    @Mock
    private GoodsApi goodsApi;

    @Mock
    private ObjectProvider<GoodsSalesProvider> goodsSalesProvider;

    private GoodsRelationDomainImpl goodsRelationDomain;

    @BeforeEach
    void setUp() {
        goodsRelationDomain = new GoodsRelationDomainImpl(
                goodsRelationRepository, marketRepository, storeGoodsApi, financeApi, goodsApi, goodsSalesProvider);
        when(goodsSalesProvider.getIfAvailable()).thenReturn(null);
    }

    /**
     * 构造选品查询入参
     *
     * @return 带分页参数的查询对象
     */
    private MarketGoodsPageQuery newRequest() {
        MarketGoodsPageQuery req = new MarketGoodsPageQuery();
        req.setPageNo(REQ_PAGE_NO);
        req.setPageSize(REQ_PAGE_SIZE);
        return req;
    }

    /**
     * 构造已绑市场
     *
     * @param marketId 市场ID
     * @return 绑定市场VO
     */
    private BindMarketVO boundMarket(Long marketId) {
        BindMarketVO vo = new BindMarketVO();
        vo.setMarketId(marketId);
        return vo;
    }

    /**
     * 构造市场商品关系
     *
     * @param goodsId 商品ID
     * @return 市场商品关系DTO
     */
    private MarketGoodsRelationDTO relation(Long goodsId) {
        MarketGoodsRelationDTO dto = new MarketGoodsRelationDTO();
        dto.setGoodsId(goodsId);
        return dto;
    }

    @Test
    @DisplayName("F1: 绑定市场但未绑任何市场 → 空分页, 不进 SPU 查询")
    void bindMarketWithoutBoundMarket_shouldReturnEmptyPage() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        when(marketRepository.queryBindMarket(any())).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            Page<GoodsRelationListVO> result = goodsRelationDomain.channelQuerySelectGoodsList(newRequest());

            assertTrue(result.getRecords().isEmpty(), "未绑市场时候选必须为空, 不得退化为全平台");
            assertEquals(0L, result.getTotal());
            verify(goodsApi, never()).spuPage(any());
            verify(goodsRelationRepository, never()).queryGoodsRelationListByDTO(any());
        }
    }

    @Test
    @DisplayName("F1: 绑定市场内无商品(关系空集) → 空分页, 不进 SPU 查询")
    void bindMarketWithEmptyCandidate_shouldShortCircuit() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        when(marketRepository.queryBindMarket(any())).thenReturn(List.of(boundMarket(BOUND_MARKET_ID)));
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any(GoodsRelationQuery.class))).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            Page<GoodsRelationListVO> result = goodsRelationDomain.channelQuerySelectGoodsList(newRequest());

            assertTrue(result.getRecords().isEmpty());
            assertEquals(0L, result.getTotal());
            verify(goodsApi, never()).spuPage(any());
        }
    }

    @Test
    @DisplayName("F2: 候选集取关系全集(不分页), 分页只作用于 SPU 查询")
    void bindMarketCandidate_shouldUseNonPagedRelationQuery() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        when(marketRepository.queryBindMarket(any())).thenReturn(List.of(boundMarket(BOUND_MARKET_ID)));
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any(GoodsRelationQuery.class)))
                .thenReturn(List.of(relation(11L), relation(12L), relation(13L)));
        when(goodsApi.spuPage(any(SpuQuery.class))).thenReturn(new Page<>());

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            goodsRelationDomain.channelQuerySelectGoodsList(newRequest());

            // 关系表查询不得复用分页版(否则候选集被截断成关系表第 N 页)
            verify(goodsRelationRepository, never()).queryGoodsRelationPage(any());
            ArgumentCaptor<SpuQuery> spuCaptor = ArgumentCaptor.forClass(SpuQuery.class);
            verify(goodsApi).spuPage(spuCaptor.capture());
            SpuQuery spuQuery = spuCaptor.getValue();
            assertEquals(List.of(11L, 12L, 13L), spuQuery.getIdList(), "候选集必须是关系全集");
            assertEquals(REQ_PAGE_NO, spuQuery.getPageNo(), "分页参数取自请求, 只作用于 SPU 查询");
            assertEquals(REQ_PAGE_SIZE, spuQuery.getPageSize());
        }
    }

    @Test
    @DisplayName("F2: 关系查询不走请求分页(关系查询对象保持默认不分页)")
    void bindMarketCandidate_relationQueryShouldNotInheritPaging() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        when(marketRepository.queryBindMarket(any())).thenReturn(List.of(boundMarket(BOUND_MARKET_ID)));
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any(GoodsRelationQuery.class)))
                .thenReturn(List.of(relation(21L)));
        when(goodsApi.spuPage(any(SpuQuery.class))).thenReturn(new Page<>());

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            goodsRelationDomain.channelQuerySelectGoodsList(newRequest());

            ArgumentCaptor<GoodsRelationQuery> relationCaptor = ArgumentCaptor.forClass(GoodsRelationQuery.class);
            verify(goodsRelationRepository).queryGoodsRelationListByDTO(relationCaptor.capture());
            GoodsRelationQuery relationQuery = relationCaptor.getValue();
            assertEquals(List.of(BOUND_MARKET_ID), relationQuery.getMarketIdList());
            assertEquals(Integer.valueOf(1), relationQuery.getPageNo(), "关系查询不得继承请求页码");
            assertEquals(Integer.MAX_VALUE, relationQuery.getPageSize(), "关系查询不得继承请求页大小");
        }
    }

    @Test
    @DisplayName("F4: 分类与销售价区间(元→分)透传到 SPU 查询")
    void filters_shouldTransferToSpuQueryInCent() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        when(marketRepository.queryBindMarket(any())).thenReturn(List.of(boundMarket(BOUND_MARKET_ID)));
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any(GoodsRelationQuery.class)))
                .thenReturn(List.of(relation(31L)));
        when(goodsApi.spuPage(any(SpuQuery.class))).thenReturn(new Page<>());

        MarketGoodsPageQuery req = newRequest();
        req.setGoodsName("苹果");
        req.setCategoryId(88L);
        req.setSalePriceL(100);
        req.setSalePriceR(260);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            goodsRelationDomain.channelQuerySelectGoodsList(req);

            ArgumentCaptor<SpuQuery> spuCaptor = ArgumentCaptor.forClass(SpuQuery.class);
            verify(goodsApi).spuPage(spuCaptor.capture());
            SpuQuery spuQuery = spuCaptor.getValue();
            assertEquals("苹果", spuQuery.getName());
            assertEquals(List.of(88L), spuQuery.getCategoryIdList());
            assertEquals(10000L, spuQuery.getSalePriceStart().getCent(), "100 元应折成 10000 分");
            assertEquals(26000L, spuQuery.getSalePriceEnd().getCent(), "260 元应折成 26000 分");
        }
    }

    @Test
    @DisplayName("F4: 指定市场属于已绑市场 → 关系查询收敛到该市场")
    void marketIdWithinBoundMarkets_shouldNarrowRelationQuery() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        when(marketRepository.queryBindMarket(any()))
                .thenReturn(List.of(boundMarket(BOUND_MARKET_ID), boundMarket(OTHER_MARKET_ID)));
        when(goodsRelationRepository.queryGoodsRelationListByDTO(any(GoodsRelationQuery.class)))
                .thenReturn(List.of(relation(41L)));
        when(goodsApi.spuPage(any(SpuQuery.class))).thenReturn(new Page<>());

        MarketGoodsPageQuery req = newRequest();
        req.setMarketId(OTHER_MARKET_ID);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            goodsRelationDomain.channelQuerySelectGoodsList(req);

            ArgumentCaptor<GoodsRelationQuery> relationCaptor = ArgumentCaptor.forClass(GoodsRelationQuery.class);
            verify(goodsRelationRepository).queryGoodsRelationListByDTO(relationCaptor.capture());
            assertEquals(List.of(OTHER_MARKET_ID), relationCaptor.getValue().getMarketIdList());
        }
    }

    @Test
    @DisplayName("F4: 指定市场不属于已绑市场 → 空分页, 不进 SPU 查询")
    void marketIdNotBound_shouldReturnEmptyPage() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.BIND_MARKET);
        when(marketRepository.queryBindMarket(any())).thenReturn(List.of(boundMarket(BOUND_MARKET_ID)));

        MarketGoodsPageQuery req = newRequest();
        req.setMarketId(OTHER_MARKET_ID);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            Page<GoodsRelationListVO> result = goodsRelationDomain.channelQuerySelectGoodsList(req);

            assertTrue(result.getRecords().isEmpty());
            verify(goodsApi, never()).spuPage(any());
        }
    }

    @Test
    @DisplayName("F4: 全平台分支忽略 marketId, 不做市场收敛")
    void allPlatform_shouldIgnoreMarketId() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        when(goodsApi.spuPage(any(SpuQuery.class))).thenReturn(new Page<>());

        MarketGoodsPageQuery req = newRequest();
        req.setMarketId(OTHER_MARKET_ID);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            goodsRelationDomain.channelQuerySelectGoodsList(req);

            verify(goodsRelationRepository, never()).queryGoodsRelationListByDTO(any());
            ArgumentCaptor<SpuQuery> spuCaptor = ArgumentCaptor.forClass(SpuQuery.class);
            verify(goodsApi).spuPage(spuCaptor.capture());
            assertNull(spuCaptor.getValue().getIdList(), "全平台分支不按市场收敛候选");
        }
    }

    @Test
    @DisplayName("F5: 排序码 3(供货价低) 未传 sortMode 时补升序")
    void supplierPriceSortCode_shouldDefaultAsc() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        when(goodsApi.spuPage(any(SpuQuery.class))).thenReturn(new Page<>());

        MarketGoodsPageQuery req = newRequest();
        req.setSortField(List.of("3"));

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            goodsRelationDomain.channelQuerySelectGoodsList(req);

            ArgumentCaptor<SpuQuery> spuCaptor = ArgumentCaptor.forClass(SpuQuery.class);
            verify(goodsApi).spuPage(spuCaptor.capture());
            assertEquals(List.of("supply_price"), spuCaptor.getValue().getSortField());
            assertEquals(List.of("ASC"), spuCaptor.getValue().getSortMode());
        }
    }

    @Test
    @DisplayName("F5: 排序码 2(销量优先) 未传 sortMode 时补降序; 显式 sortMode 原样沿用")
    void saleNumSortCode_shouldDefaultDescAndKeepExplicitMode() {
        when(financeApi.getPalletScope(CHANNEL_ID)).thenReturn(ChannelEnum.PalletScope.ALL_PLATFORM);
        when(goodsApi.spuPage(any(SpuQuery.class))).thenReturn(new Page<>());

        MarketGoodsPageQuery req = newRequest();
        req.setSortField(List.of("2"));

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            goodsRelationDomain.channelQuerySelectGoodsList(req);

            ArgumentCaptor<SpuQuery> spuCaptor = ArgumentCaptor.forClass(SpuQuery.class);
            verify(goodsApi).spuPage(spuCaptor.capture());
            assertEquals(List.of("DESC"), spuCaptor.getValue().getSortMode());
        }

        MarketGoodsPageQuery explicitReq = newRequest();
        explicitReq.setSortField(List.of("2"));
        explicitReq.setSortMode(List.of("ASC"));
        when(goodsApi.spuPage(any(SpuQuery.class))).thenReturn(new Page<>());

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);

            goodsRelationDomain.channelQuerySelectGoodsList(explicitReq);

            ArgumentCaptor<SpuQuery> spuCaptor = ArgumentCaptor.forClass(SpuQuery.class);
            verify(goodsApi, org.mockito.Mockito.times(2)).spuPage(spuCaptor.capture());
            assertEquals(List.of("ASC"), spuCaptor.getAllValues().get(1).getSortMode(), "显式方向优先于码表默认");
        }
    }
}
