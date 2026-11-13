package com.newzkl.platform.base.biz.goods.application.service;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.application.provider.GoodsTagProvider;
import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagsRpcQuery;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class SpuTagQueryContractTest {
    @Test
    void failedBatchClearsTagsAndDoesNotChangeGoods() {
        GoodsTagProvider provider = mock(GoodsTagProvider.class);
        when(provider.current(any(), any())).thenThrow(new IllegalStateException("injected read failure"));
        SpuVO row = new SpuVO();
        row.setId(8L);
        row.setName("原商品");
        SpuTagQueryService service = new SpuTagQueryService(provider);
        service.fill(List.of(row, row));
        assertTrue(row.getTags().isEmpty());
        assertEquals("原商品", row.getName());
        service.fill(List.of());
        verify(provider).current(argThat(query -> query.getSpuIds().equals(List.of(8L))), isNull());
    }

    @Test
    void tagsAreOutputOnlyAndCannotBeForgedByGoodsInput() throws Exception {
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        SpuVO input = mapper.readValue(
                "{\"id\":1,\"tags\":[{\"code\":\"HIGH_MARGIN\",\"deliveryDays\":9}]}", SpuVO.class);
        assertTrue(input.getTags().isEmpty());
    }

    @Test
    void returnsOnlyAuthorizedBatchResultsAndKeepsOriginalGoodsFields() {
        GoodsTagProvider dependency = mock(GoodsTagProvider.class);
        DisplayTagVO visible = new DisplayTagVO("NEW_PRODUCT", null);
        when(dependency.current(any(GoodsTagsRpcQuery.class), any()))
                .thenReturn(List.of(new SpuTagsVO(1L, List.of(visible))));
        SpuVO row = new SpuVO();
        row.setId(1L);
        SpuTagQueryService service = new SpuTagQueryService(dependency);
        List<SpuVO> result = service.fill(List.of(row));
        assertEquals(List.of(visible), result.getFirst().getTags());
        assertEquals(1L, result.getFirst().getId());
        assertTrue(service.fill(List.of()).isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void reusesUploadVideoFlagWhenFlagsAreReady() {
        GoodsTagProvider dependency = mock(GoodsTagProvider.class);
        when(dependency.current(any(GoodsTagsRpcQuery.class), any()))
                .thenReturn(List.of(new SpuTagsVO(1L, List.of())));
        SpuTagQueryService service = new SpuTagQueryService(dependency);
        SpuVO withVideo = new SpuVO();
        withVideo.setId(1L);
        withVideo.setUploadVideoFlag(1);
        SpuVO withoutVideo = new SpuVO();
        withoutVideo.setId(2L);
        withoutVideo.setUploadVideoFlag(0);
        service.fill(List.of(withVideo, withoutVideo));
        ArgumentCaptor<Set<Long>> captor = ArgumentCaptor.forClass(Set.class);
        verify(dependency).current(any(GoodsTagsRpcQuery.class), captor.capture());
        assertEquals(Set.of(1L), captor.getValue());
    }

    @Test
    @SuppressWarnings("unchecked")
    void letsProviderQueryWhenUploadVideoFlagIsMissing() {
        GoodsTagProvider dependency = mock(GoodsTagProvider.class);
        when(dependency.current(any(GoodsTagsRpcQuery.class), any()))
                .thenReturn(List.of(new SpuTagsVO(1L, List.of())));
        SpuTagQueryService service = new SpuTagQueryService(dependency);
        SpuVO row = new SpuVO();
        row.setId(1L);
        service.fill(List.of(row));
        ArgumentCaptor<Set<Long>> captor = ArgumentCaptor.forClass(Set.class);
        verify(dependency).current(any(GoodsTagsRpcQuery.class), captor.capture());
        assertNull(captor.getValue());
    }
}
