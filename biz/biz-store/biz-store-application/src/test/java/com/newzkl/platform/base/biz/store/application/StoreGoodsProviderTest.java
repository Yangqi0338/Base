package com.newzkl.platform.base.biz.store.application;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import org.mockito.ArgumentCaptor;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 铺货详情供货价装配测试 (96-R3)
 *
 * <p>背景: 铺货装配曾以 {@code spu.unit_price}(建议零售价)填充 spuSupplyPrice,
 * 订单侧据此算供应商货款, 导致结算价取建议零售价。修复后: SKU 供货价优先,
 * 空则退 SPU 聚合供货价起始, 两者皆空留空由下单侧拦截。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("铺货详情-供货价装配口径(96-R3)")
class StoreGoodsProviderTest {

    /** SPU ID */
    private static final Long SPU_ID = 10L;
    /** SKU ID */
    private static final Long SKU_ID = 100L;
    /** 建议零售价(分) */
    private static final long UNIT_PRICE_CENT = 9_999L;
    /** SKU 供货价(分) */
    private static final long SKU_SUPPLY_CENT = 1_234L;
    /** SPU 聚合供货价起始(分) */
    private static final long SPU_SUPPLY_CENT = 700L;

    @Mock
    private StoreGoodsDomain storeGoodsDomain;
    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private GoodsApi goodsApi;

    @InjectMocks
    private StoreGoodsProvider storeGoodsProvider;

    /**
     * SKU 有供货价: spuSupplyPrice 取 SKU 供货价, 不得取建议零售价
     */
    @Test
    @DisplayName("SKU 有供货价: spuSupplyPrice = sku.supplyPrice")
    void shouldUseSkuSupplyPrice() {
        mockGoods(Money.of(SKU_SUPPLY_CENT), Money.of(SPU_SUPPLY_CENT));

        StoreGoodsDetailRpcVO detail = singleDetail();

        assertEquals("P-42", detail.getOutSpuId());
        assertEquals(PlatformTypeEnum.LE_TAI, detail.getPlatformType());
        assertEquals(SKU_SUPPLY_CENT, detail.getSkuSupplyPrice().getCent(), "SKU 供货价");
        assertEquals(SKU_SUPPLY_CENT, detail.getSpuSupplyPrice().getCent(),
                "SPU 级供货价取 SKU 供货价, 不能是建议零售价 " + UNIT_PRICE_CENT);
    }

    /**
     * SKU 供货价为空: 退 SPU 聚合供货价起始
     */
    @Test
    @DisplayName("SKU 供货价为空: spuSupplyPrice 退 SPU 聚合供货价")
    void shouldFallbackToSpuAggregatedPrice() {
        mockGoods(null, Money.of(SPU_SUPPLY_CENT));

        StoreGoodsDetailRpcVO detail = singleDetail();

        assertNull(detail.getSkuSupplyPrice(), "SKU 供货价为空");
        assertEquals(SPU_SUPPLY_CENT, detail.getSpuSupplyPrice().getCent(), "兜底 SPU 聚合供货价");
    }

    /**
     * SKU 与 SPU 供货价皆空: 留空给下单侧显式拦截, 不得回退建议零售价
     */
    @Test
    @DisplayName("供货价皆空: 留空不回退建议零售价")
    void shouldKeepNullWhenAllSupplyPriceMissing() {
        mockGoods(null, null);

        StoreGoodsDetailRpcVO detail = singleDetail();

        assertNull(detail.getSpuSupplyPrice(), "不得用建议零售价 " + UNIT_PRICE_CENT + " 充当供货价");
    }

    @Test
    void selectedSkuReadsAreScopedToChannelStoreAndSkuType() {
        StoreGoodsDTO sku = new StoreGoodsDTO();
        sku.setId(200L);
        sku.setGoodsId(100L);
        sku.setSkuId(20L);
        when(storeGoodsDomain.list(any())).thenReturn(List.of(sku));

        assertEquals(200L, storeGoodsProvider.listSkuBySelectedSpuIds(
                StoreGoodsIdsRpcQuery.of(42L, List.of(100L))).getFirst().getId());
        assertEquals(20L, storeGoodsProvider.listSelectedSkuByIds(
                StoreGoodsIdsRpcQuery.of(42L, List.of(200L))).getFirst().getSkuId());
        assertEquals(List.of(), storeGoodsProvider.listSelectedSkuByIds(
                StoreGoodsIdsRpcQuery.of(List.of(200L))));

        ArgumentCaptor<StoreGoodsQuery> queries = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsDomain, times(2)).list(queries.capture());
        queries.getAllValues().forEach(query -> {
            assertEquals(42L, query.getChannelId());
            assertEquals(List.of(42L), query.getStoreIds());
            assertEquals(StoreGoodsEnum.Type.SKU, query.getDataType());
        });
        assertEquals(List.of(100L), queries.getAllValues().getFirst().getGoodsIds());
        assertEquals(List.of(200L), queries.getAllValues().getLast().getIdList());
    }

    /**
     * 组装铺货结果
     *
     * @return 单条铺货明细
     */
    private StoreGoodsDetailRpcVO singleDetail() {
        List<StoreGoodsDetailRpcVO> detailList = storeGoodsProvider.listByIdList(StoreGoodsIdsRpcQuery.of(List.of(1L)));
        assertEquals(1, detailList.size(), "单条铺货明细");
        return detailList.get(0);
    }

    /**
     * 装配 SPU / SKU 货源数据
     *
     * @param skuSupplyPrice SKU 供货价, 可空
     * @param spuSupplyPrice SPU 聚合供货价起始, 可空
     */
    private void mockGoods(Money skuSupplyPrice, Money spuSupplyPrice) {
        StoreGoodsDTO storeGoods = new StoreGoodsDTO();
        storeGoods.setId(1L);
        storeGoods.setGoodsId(SPU_ID);
        storeGoods.setSpuId(SPU_ID);
        storeGoods.setSkuId(SKU_ID);
        storeGoods.setUnitPrice(Money.of(UNIT_PRICE_CENT));

        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setOutSpuId("P-42");
        spu.setPlatformType(PlatformTypeEnum.LE_TAI);
        spu.setUnitPrice(Money.of(UNIT_PRICE_CENT));
        spu.setSupplierPriceBegan(spuSupplyPrice);

        ApiSkuVO sku = new ApiSkuVO();
        sku.setId(SKU_ID);
        sku.setSupplyPrice(skuSupplyPrice);
        sku.setUnitPrice(Money.of(UNIT_PRICE_CENT));

        when(storeGoodsDomain.list(any())).thenReturn(List.of(storeGoods));
        when(goodsApi.spuList(anyList())).thenReturn(List.of(spu));
        when(goodsApi.skuListBySpuIds(anyList())).thenReturn(List.of(sku));
    }

    @Test
    void onlyChannelOwnedSpuRecordsAreProcurementSubscriptions() {
        var own = new StoreGoodsDTO();
        own.setStoreId(7L);
        own.setChannelId(7L);
        var other = new StoreGoodsDTO();
        other.setChannelId(8L);
        other.setStoreId(9L);
        when(storeGoodsDomain.list(any())).thenReturn(List.of(own, own, other));
        assertEquals(List.of(7L), storeGoodsProvider.selectedChannelIds(
                com.newzkl.platform.base.biz.store.facade.model.SpuIdRpcReq.of(10L)));
        ArgumentCaptor<StoreGoodsQuery> query = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsDomain).list(query.capture());
        assertEquals(List.of(10L), query.getValue().getSpuIdList());
        assertEquals(StoreGoodsEnum.Type.SPU, query.getValue().getDataType());
    }
}
