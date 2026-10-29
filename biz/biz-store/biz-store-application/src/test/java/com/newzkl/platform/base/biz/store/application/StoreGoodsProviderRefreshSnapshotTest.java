package com.newzkl.platform.base.biz.store.application;

import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.model.SpuIdRpcReq;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code StoreGoodsProvider} 采购价快照刷新委托测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("铺货采购价快照刷新委托")
class StoreGoodsProviderRefreshSnapshotTest {

    private static final Long SPU_ID = 9001L;

    @Mock
    private StoreGoodsDomain storeGoodsDomain;

    @Mock
    private StoreGoodsRepository storeGoodsRepository;

    @Mock
    private GoodsApi goodsApi;

    private StoreGoodsProvider storeGoodsProvider;

    @BeforeEach
    void setUp() {
        storeGoodsProvider = new StoreGoodsProvider(storeGoodsDomain, storeGoodsRepository, goodsApi);
    }

    @Test
    @DisplayName("按商品主键委托领域刷新并返回行数")
    void shouldDelegateRefreshSnapshot() {
        when(storeGoodsDomain.refreshSnapshot(SPU_ID)).thenReturn(3);

        int rows = storeGoodsProvider.refreshSnapshot(SpuIdRpcReq.of(SPU_ID));

        assertEquals(3, rows);
        verify(storeGoodsDomain).refreshSnapshot(SPU_ID);
    }
}
