package com.newzkl.platform.base.biz.content.domain.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.content.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.InteractionApi;
import com.newzkl.platform.base.biz.content.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoCategoryRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.VideoRepository;
import com.newzkl.platform.base.biz.content.model.entity.VideoDTO;
import com.newzkl.platform.base.biz.content.model.res.VideoCategoryRes;
import com.newzkl.platform.base.biz.content.model.vo.VideoCategoryWeightVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoDomainImplRecommendTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private VideoRepository videoRepository;
    @Mock
    private VideoCategoryRepository videoCategoryRepository;
    @Mock
    private AccountApi accountApi;
    @Mock
    private InteractionApi interactionApi;
    @Mock
    private StoreGoodsApi storeGoodsApi;

    @InjectMocks
    private VideoDomainImpl videoDomain;

    @BeforeEach
    void setUp() {
        VideoCategoryRes category = new VideoCategoryRes();
        category.setId(1L);
        when(videoCategoryRepository.getCategoryList(any())).thenReturn(List.of(category));
        when(videoCategoryRepository.getCategoryWeightList())
                .thenReturn(List.of(new VideoCategoryWeightVO(1L, 20)));
        when(accountApi.listAccountByIds(anyList())).thenReturn(List.of());
        when(interactionApi.countVideoAction(any(), anyList())).thenReturn(Map.of());
    }

    @Test
    void getRecommendListReturnsNormalVideoTypeWithoutStoreGoods() {
        when(videoRepository.getVideoList(any()))
                .thenReturn(List.of(video(11L, VideoEnum.Type.NORMAL, null)));

        JsonNode response = objectMapper.valueToTree(videoDomain.getRecommendList());
        JsonNode normalVideo = responseById(response, 11L);

        assertThat(normalVideo.has("type")).isTrue();
        assertThat(normalVideo.get("type").asInt()).isEqualTo(0);
        assertThat(normalVideo.has("storeGoods")).isTrue();
        assertThat(normalVideo.get("storeGoods").isNull()).isTrue();
        verifyNoInteractions(storeGoodsApi);
    }

    @Test
    void getRecommendListReturnsStoreGoodsForEachGoodsVideo() {
        when(videoRepository.getVideoList(any())).thenReturn(List.of(
                video(21L, VideoEnum.Type.GOODS_VIDEO, 2001L),
                video(22L, VideoEnum.Type.GOODS_VIDEO, 2002L),
                video(23L, VideoEnum.Type.GOODS_VIDEO, 2001L),
                video(24L, VideoEnum.Type.GOODS_VIDEO, 2003L)
        ));
        when(storeGoodsApi.listByIds(anyList()))
                .thenReturn(List.of(storeGoods(2001L), storeGoods(2002L)));

        JsonNode response = objectMapper.valueToTree(videoDomain.getRecommendList());
        JsonNode first = responseById(response, 21L);
        JsonNode second = responseById(response, 22L);
        JsonNode duplicate = responseById(response, 23L);
        JsonNode missing = responseById(response, 24L);

        assertThat(first.has("storeGoods")).isTrue();
        assertThat(first.get("storeGoods").get("id").asLong()).isEqualTo(2001L);
        assertThat(second.get("storeGoods").get("id").asLong()).isEqualTo(2002L);
        assertThat(duplicate.get("storeGoods").get("id").asLong()).isEqualTo(2001L);
        assertThat(first.get("type").asInt()).isEqualTo(1);
        assertThat(first.get("materialId").asLong()).isEqualTo(1021L);
        assertThat(second.get("type").asInt()).isEqualTo(1);
        assertThat(missing.has("storeGoods")).isTrue();
        assertThat(missing.get("storeGoods").isNull()).isTrue();
        verify(storeGoodsApi).listByIds(argThat(ids -> ids.size() == 3
                && ids.containsAll(List.of(2001L, 2002L, 2003L))));
    }

    @Test
    void getRecommendListOnlyRequestsNormallyLinkedVideos() {
        when(videoRepository.getVideoList(any()))
                .thenReturn(List.of(video(11L, VideoEnum.Type.NORMAL, null)));

        videoDomain.getRecommendList();

        verify(videoRepository).getVideoList(argThat(query -> query.getState() == VideoEnum.State.NORMAL));
    }

    @Test
    void getRecommendListReturnsVideoDisplaySnapshots() {
        VideoDTO video = video(31L, VideoEnum.Type.GOODS_VIDEO, null);
        video.setDescription("视频描述快照");
        video.setSpuName("商品展示名快照");
        when(videoRepository.getVideoList(any())).thenReturn(List.of(video));

        JsonNode response = objectMapper.valueToTree(videoDomain.getRecommendList());
        JsonNode item = responseById(response, 31L);

        assertThat(item.get("description").asText()).isEqualTo("视频描述快照");
        assertThat(item.get("spuName").asText()).isEqualTo("商品展示名快照");
    }

    private VideoDTO video(Long id, VideoEnum.Type type, Long storeGoodsId) {
        VideoDTO video = new VideoDTO();
        video.setId(id);
        video.setMaterialId(id + 1000L);
        video.setType(type);
        video.setGoodsId(storeGoodsId);
        video.setIssuerId(100L);
        return video;
    }

    private StoreGoodsDetailRpcVO storeGoods(long id) {
        StoreGoodsDetailRpcVO storeGoods = new StoreGoodsDetailRpcVO();
        storeGoods.setId(id);
        return storeGoods;
    }

    private JsonNode responseById(JsonNode response, long id) {
        for (JsonNode item : response) {
            if (item.get("id").asLong() == id) {
                return item;
            }
        }
        throw new AssertionError("推荐响应缺少视频 " + id);
    }
}
