package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ContentApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserCollectionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.req.DistributionsUpdateReq;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsUpdateAggReq;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoreGoodsDomainImplDistributionVideoTest {

    private static final long SPU_ID = 1001L;

    private final ObjectMapper objectMapper = new ObjectMapper();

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

    @InjectMocks
    private StoreGoodsDomainImpl storeGoodsDomain;

    @Test
    void getDistributionGoodsDetailReturnsSpuVideoPathsInOrder() {
        ApiSpuVO spu = mockDistributionDetail();
        spu.setVideo(List.of("https://cdn.example.com/first.mp4", "https://cdn.example.com/second.mp4"));

        DistributionGoodsDetailRes response = storeGoodsDomain.getDistributionGoodsDetail(10L, 20L);

        JsonNode video = objectMapper.valueToTree(response).get("video");
        assertThat(video).isNotNull();
        assertThat(video.isArray()).isTrue();
        assertThat(video).extracting(JsonNode::asText)
                .containsExactly("https://cdn.example.com/first.mp4", "https://cdn.example.com/second.mp4");
    }

    @Test
    void getDistributionGoodsDetailReturnsNullVideoWhenSpuVideoIsNull() {
        ApiSpuVO spu = mockDistributionDetail();
        spu.setVideo(null);

        DistributionGoodsDetailRes response = storeGoodsDomain.getDistributionGoodsDetail(10L, 20L);

        JsonNode responseJson = objectMapper.valueToTree(response);
        assertThat(responseJson.has("video")).isTrue();
        assertThat(responseJson.get("video").isNull()).isTrue();
    }

    @Test
    void updateAggPropagatesOfflineVideoFailure() {
        StoreGoodsUpdateAggReq req = new StoreGoodsUpdateAggReq();
        req.setChannelId(10L);
        DistributionsUpdateReq updateReq = new DistributionsUpdateReq();
        updateReq.setId(20L);
        updateReq.setMaterialId(30L);
        req.setUpdateReqs(List.of(updateReq));

        StoreGoodsDTO storeGoods = new StoreGoodsDTO();
        storeGoods.setId(20L);
        storeGoods.setSpuId(SPU_ID);
        storeGoods.setDataType(StoreGoodsEnum.Type.SPU);
        storeGoods.setVideoId(40L);
        when(storeGoodsRepository.queryDistributionsByIds(10L, List.of(20L))).thenReturn(List.of(storeGoods));
        BusinessException failure = new BusinessException(BaseErrorCode.NODATA, "视频不存在");
        doThrow(failure).when(contentApi).offlineGoodsVideo(40L);

        assertThatThrownBy(() -> storeGoodsDomain.updateAgg(req)).isSameAs(failure);
    }

    private ApiSpuVO mockDistributionDetail() {
        StoreGoodsDTO storeGoods = new StoreGoodsDTO();
        storeGoods.setSpuId(SPU_ID);
        storeGoods.setState(StoreGoodsEnum.State.LISTED);
        when(storeGoodsRepository.queryDistributionsList(any()))
                .thenReturn(List.of(storeGoods), List.of());
        when(goodsApi.skuList(SPU_ID)).thenReturn(List.of());

        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU_ID);
        when(goodsApi.spu(SPU_ID)).thenReturn(spu);
        return spu;
    }
}
