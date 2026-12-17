package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.impl.MarketGoodsServiceImpl;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.SupplierMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketGoodsCategoryRes;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketGoodsCategoryRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.SupplierMarketGoodsRes;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.mq.model.port.MarketCatalogNotifyApi;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum.GoodsRelation;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MarketGoodsServiceImplTest {

    private static final Long MARKET_ID = 10L;
    private static final Long GOODS_ID = 30L;
    private static final Long CATEGORY_ID = 40L;

    private final GoodsRelationDomain goodsRelationDomain = mock(GoodsRelationDomain.class);
    private final MarketDomain marketDomain = mock(MarketDomain.class);
    private final GoodsRelationRepository repository = mock(GoodsRelationRepository.class);
    private final GoodsApi goodsApi = mock(GoodsApi.class);
    private final MarketCatalogNotifyApi catalogNotifyApi = mock(MarketCatalogNotifyApi.class);
    private final MarketGoodsServiceImpl service = new MarketGoodsServiceImpl(
            goodsRelationDomain, marketDomain, repository, goodsApi, catalogNotifyApi);

    @Test
    void acceptsGoodsFromAnyOwnerAndSyncsOnlyNewRelations() {
        when(goodsRelationDomain.saveGoodsRelation(any())).thenReturn(List.of(GOODS_ID));
        when(repository.representedCategoryIds(MARKET_ID)).thenReturn(List.of(CATEGORY_ID));

        service.saveMarketGoodsRelation(request(GOODS_ID, GOODS_ID));

        ArgumentCaptor<UpdateMarketDataReq> count = ArgumentCaptor.forClass(UpdateMarketDataReq.class);
        verify(marketDomain).alterMarketData(count.capture());
        assertEquals(MarketEnum.NumType.GOODS_NUM, count.getValue().getType());
        assertEquals(1, count.getValue().getAlterNum());
        verify(repository).batchSaveGoodsRelation(argThat(rows -> rows.size() == 1
                && rows.getFirst().getRelationType() == GoodsRelation.MARKET_SPU_CATEGORY
                && CATEGORY_ID.equals(rows.getFirst().getGoodsId())));
        verify(catalogNotifyApi).goodsChanged(MARKET_ID, List.of(GOODS_ID), List.of());
    }

    @Test
    void duplicateAddSkipsCountCategoryAndNotification() {
        when(goodsRelationDomain.saveGoodsRelation(any())).thenReturn(List.of());
        service.saveMarketGoodsRelation(request(GOODS_ID));
        verifyNoInteractions(marketDomain, repository, catalogNotifyApi);
    }

    @Test
    void supplierAccountIsTakenFromSecurityAndFreightIsLoadedOncePerPage() {
        SupplierMarketGoodsQuery query = new SupplierMarketGoodsQuery();
        query.setAccountId(60L);
        SupplierMarketGoodsRes first = new SupplierMarketGoodsRes();
        SupplierMarketGoodsRes second = new SupplierMarketGoodsRes();
        first.setFreightTemplateId(70L);
        second.setFreightTemplateId(70L);
        Page<SupplierMarketGoodsRes> source = new Page<>(1, 10, 2);
        source.setRecords(List.of(first, second));
        FreightTemplateInfo template = new FreightTemplateInfo();
        when(repository.supplierMarketGoods(60L, query)).thenReturn(source);
        when(goodsApi.freightTemplates(List.of(70L))).thenReturn(Map.of(70L, template));

        try {
            loginAs(AccountEnum.Identity.SUPPLIER);
            assertSame(source, service.supplierMarketGoods(query));
        } finally {
            SecurityContextHolder.remove();
        }
        assertSame(template, first.getFreightTemplate());
        assertSame(template, second.getFreightTemplate());
        verify(goodsApi).freightTemplates(List.of(70L));
    }

    @Test
    void supplierCategoriesAreScopedByCurrentSupplierAccount() {
        MarketGoodsRelationDTO relation = new MarketGoodsRelationDTO();
        relation.setMarketId(MARKET_ID);
        when(repository.queryGoodsRelationListByDTO(any())).thenReturn(List.of(relation));
        List<MarketGoodsCategoryRes> categories = List.of(new MarketGoodsCategoryRes(CATEGORY_ID, "分类", 0L, ""));
        when(repository.marketGoodsCategories(List.of(MARKET_ID))).thenReturn(categories);
        try {
            loginAs(AccountEnum.Identity.SUPPLIER);
            assertEquals(categories, service.marketGoodsCategories(60L));
        } finally {
            SecurityContextHolder.remove();
        }
        verify(repository).queryGoodsRelationListByDTO(argThat(query -> query.getTargetIdList() != null
                && query.getTargetIdList().contains(60L)));
        verify(repository).marketGoodsCategories(List.of(MARKET_ID));
    }

    private void loginAs(AccountEnum.Identity identity) {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, "60");
        SecurityContextHolder.set(TokenConstants.DETAILS_IDENTITY, identity.getCode().toString());
    }

    private SaveGoodsRelationReq request(Long... goodsIds) {
        SaveGoodsRelationReq req = new SaveGoodsRelationReq();
        req.setMarketId(MARKET_ID);
        req.setGoodsIds(List.of(goodsIds));
        return req;
    }
}
