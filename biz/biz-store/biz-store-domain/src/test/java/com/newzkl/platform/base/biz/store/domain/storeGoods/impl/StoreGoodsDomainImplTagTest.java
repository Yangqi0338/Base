package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsTagEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.vo.GoodsTagVO;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/**
 * 铺货列表与详情标签回填测试
 *
 * <p>标签取当前商品主数据, 不复用 {@code goods_info} 写入时快照</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("铺货列表与详情标签回填")
class StoreGoodsDomainImplTagTest {

    private static final Long SPU_ID = 10L;
    private static final Long CHANNEL_ID = 5L;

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

    private StoreGoodsDomainImpl storeGoodsDomain;

    @BeforeEach
    void setUp() {
        storeGoodsDomain = new StoreGoodsDomainImpl(storeGoodsRepository, goodsApi, marketApi,
                channelApi, goodsSeatApi, userCollectionApi, goodsSalesProvider, accountApi, null);
    }

    @Test
    @DisplayName("列表: 用当前商品数据回填标签")
    void queryDistributions_shouldFillTags() {
        StoreGoodsQuery query = new StoreGoodsQuery();
        StoreGoodsDTO dto = distributionRow();
        Page<StoreGoodsDTO> page = new Page<>(1, 10);
        page.setRecords(List.of(dto));
        page.setTotal(1);
        when(storeGoodsRepository.page(query)).thenReturn(page);
        when(accountApi.queryChannel(anyList())).thenReturn(Map.of());
        when(goodsApi.spuList(List.of(SPU_ID))).thenReturn(List.of(apiSpu(true, false)));
        when(goodsApi.skuListBySpuIds(anyList())).thenReturn(List.of());

        Page<StoreGoodsRes> result = storeGoodsDomain.queryDistributions(query);

        assertEquals(1, result.getRecords().get(0).getTagList().size());
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(),
                result.getRecords().get(0).getTagList().get(0).getCode());
    }

    @Test
    @DisplayName("详情: 用当前商品数据回填标签")
    void getDistributionGoodsDetail_shouldFillTags() {
        when(storeGoodsRepository.queryDistributionsList(any()))
                .thenReturn(List.of(distributionRow()), List.of());
        when(goodsApi.spu(SPU_ID)).thenReturn(apiSpu(true, true));
        when(goodsApi.skuList(SPU_ID)).thenReturn(List.of());

        DistributionGoodsDetailRes result =
                storeGoodsDomain.getDistributionGoodsDetail(CHANNEL_ID, SPU_ID);

        assertEquals(2, result.getTagList().size());
        assertEquals(GoodsTagEnum.SHORT_VIDEO.getCode(), result.getTagList().get(0).getCode());
        assertEquals(GoodsTagEnum.DELIVER_WITHIN_48H.getCode(), result.getTagList().get(1).getCode());
    }

    private static StoreGoodsDTO distributionRow() {
        StoreGoodsDTO dto = new StoreGoodsDTO();
        dto.setSpuId(SPU_ID);
        dto.setChannelId(CHANNEL_ID);
        dto.setState(StoreGoodsEnum.State.LISTED);
        return dto;
    }

    private static ApiSpuVO apiSpu(boolean deliverWithin48h, boolean hasVideo) {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        spu.setName("goods-" + SPU_ID);
        spu.setImg("img-" + SPU_ID);
        spu.setDeliverTimeType(deliverWithin48h
                ? SpuEnum.DeliverTimeType.DAY_LESS_2
                : SpuEnum.DeliverTimeType.DAY_LESS_3);
        List<GoodsTagVO> tags = new ArrayList<>();
        if (hasVideo) {
            tags.add(GoodsTagEnum.SHORT_VIDEO.toVO());
        }
        if (deliverWithin48h) {
            tags.add(GoodsTagEnum.DELIVER_WITHIN_48H.toVO());
        }
        spu.setTagList(tags);
        return spu;
    }
}
