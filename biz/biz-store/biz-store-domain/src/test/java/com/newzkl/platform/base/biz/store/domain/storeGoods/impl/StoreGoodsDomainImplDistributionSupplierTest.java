package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ContentApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreGoodsMarketActivityApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 铺货列表供应商名称过滤与供应商展示回填用例
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
class StoreGoodsDomainImplDistributionSupplierTest {

    private static final long SPU_ID = 1001L;
    private static final long SUPPLIER_ACCOUNT_ID = 88L;

    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private MarketApi marketApi;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private GoodsSeatApi goodsSeatApi;
    @Mock
    private UserCollectionApi userCollectionApi;
    @Mock
    private ObjectProvider<GoodsSalesProvider> goodsSalesProvider;
    @Mock
    private AccountApi accountApi;
    @Mock
    private ContentApi contentApi;
    @Mock
    private StoreGoodsMarketActivityApi marketActivityApi;

    @InjectMocks
    private StoreGoodsDomainImpl storeGoodsDomain;

    @Test
    void supplierNameResolvesToSpuIdFilterAndFillsSupplierDisplay() {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSupplierName("骆驼");
        mockRepositoryPage();
        when(accountApi.queryChannel(anyList())).thenReturn(Map.of());
        when(accountApi.querySupplier("骆驼")).thenReturn(List.of(SUPPLIER_ACCOUNT_ID));
        when(goodsApi.spuIdsByAccountIds(List.of(SUPPLIER_ACCOUNT_ID))).thenReturn(List.of(SPU_ID));
        when(goodsApi.spuList(List.of(SPU_ID))).thenReturn(List.of(spu(SUPPLIER_ACCOUNT_ID)));
        when(accountApi.querySupplierByIds(List.of(SUPPLIER_ACCOUNT_ID)))
                .thenReturn(Map.of(SUPPLIER_ACCOUNT_ID, accountInfo(SUPPLIER_ACCOUNT_ID, "骆驼服饰工厂")));

        Page<StoreGoodsRes> resPage = storeGoodsDomain.queryDistributions(query);

        // 供应商名称解析后并入 spuIdList, 且不透传到仓储层
        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).page(queryCaptor.capture());
        assertThat(queryCaptor.getValue().getSpuIdList()).containsExactly(SPU_ID);
        assertThat(queryCaptor.getValue().getSupplierName()).isNull();

        assertThat(resPage.getRecords()).hasSize(1);
        StoreGoodsRes res = resPage.getRecords().get(0);
        assertThat(res.getSupplierId()).isEqualTo(SUPPLIER_ACCOUNT_ID);
        assertThat(res.getSupplierName()).isEqualTo("骆驼服饰工厂");
        assertThat(res.getSupplier()).isNotNull();
    }

    @Test
    void supplierNameNoMatchReturnsEmptyPageWithoutRepositoryCall() {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSupplierName("不存在");
        when(accountApi.querySupplier("不存在")).thenReturn(List.of());

        Page<StoreGoodsRes> resPage = storeGoodsDomain.queryDistributions(query);

        assertThat(resPage.getRecords()).isEmpty();
        verifyNoInteractions(storeGoodsRepository, goodsApi);
    }

    @Test
    void supplierNameIntersectsWithExistingSpuIdList() {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSupplierName("骆驼");
        query.setSpuIdList(List.of(SPU_ID, 2002L));
        mockRepositoryPage();
        when(accountApi.querySupplier("骆驼")).thenReturn(List.of(SUPPLIER_ACCOUNT_ID));
        when(goodsApi.spuIdsByAccountIds(List.of(SUPPLIER_ACCOUNT_ID))).thenReturn(List.of(2002L, 3003L));
        when(goodsApi.spuList(anyList())).thenReturn(List.of());
        when(goodsApi.skuListBySpuIds(anyList())).thenReturn(List.of());

        storeGoodsDomain.queryDistributions(query);

        ArgumentCaptor<StoreGoodsQuery> queryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).page(queryCaptor.capture());
        // 两个条件同时传按 AND 收敛: 3003 不在入参商品集合内, 剔除
        assertThat(queryCaptor.getValue().getSpuIdList()).containsExactly(2002L);
    }

    @Test
    void blankSupplierNameSkipsSupplierResolution() {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSupplierName(" ");
        mockRepositoryPage();
        when(accountApi.queryChannel(anyList())).thenReturn(Map.of());
        when(goodsApi.spuList(anyList())).thenReturn(List.of());
        when(goodsApi.skuListBySpuIds(anyList())).thenReturn(List.of());

        Page<StoreGoodsRes> resPage = storeGoodsDomain.queryDistributions(query);

        assertThat(resPage.getRecords()).hasSize(1);
        verify(accountApi, never()).querySupplier(anyString());
        verify(accountApi, never()).querySupplierByIds(anyList());
    }

    private void mockRepositoryPage() {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setId(1L);
        row.setSpuId(SPU_ID);
        row.setChannelId(10L);
        Page<StoreGoodsDTO> page = new Page<>();
        page.setRecords(List.of(row));
        when(storeGoodsRepository.page(any(StoreGoodsQuery.class))).thenReturn(page);
    }

    private static ApiSpuVO spu(Long accountId) {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setAccountId(accountId);
        return spu;
    }

    private static AccountInfo accountInfo(Long id, String nickname) {
        AccountInfo info = new AccountInfo();
        info.setNickname(nickname);
        return info;
    }
}
