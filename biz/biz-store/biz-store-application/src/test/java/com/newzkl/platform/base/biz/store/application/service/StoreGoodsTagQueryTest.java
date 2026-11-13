package com.newzkl.platform.base.biz.store.application.service;

import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class StoreGoodsTagQueryTest {
    @Test
    void multipleDistributionsReadOneOriginalSpuAndRecoverFromTagFailure() {
        GoodsTagApi api = mock(GoodsTagApi.class);
        when(api.current(anyList(), any())).thenThrow(new IllegalStateException("injected read failure"));
        StoreGoodsRes first = new StoreGoodsRes();
        first.setGoodsId(800L);
        first.setSpuId(8L);
        StoreGoodsRes second = new StoreGoodsRes();
        second.setGoodsId(801L);
        second.setSpuId(8L);
        StoreGoodsTagService service = new StoreGoodsTagService(api);
        service.fill(List.of(first, second));
        service.fill(List.of());
        assertTrue(first.getTags().isEmpty());
        assertEquals(800L, first.getGoodsId());
        verify(api).current(eq(List.of(8L)), any());
    }

    @Test
    void returnsOnlyAuthorizedBatchResultsAndKeepsOriginalGoodsFields() {
        GoodsTagApi dependency = mock(GoodsTagApi.class);
        DisplayTagVO visible = new DisplayTagVO("NEW_PRODUCT", null);
        when(dependency.current(eq(List.of(1L)), any()))
                .thenReturn(List.of(new SpuTagsVO(1L, List.of(visible))));
        StoreGoodsRes row = new StoreGoodsRes();
        row.setSpuId(1L);
        StoreGoodsTagService service = new StoreGoodsTagService(dependency);
        List<StoreGoodsRes> result = service.fill(List.of(row));
        assertEquals(List.of(visible), result.getFirst().getTags());
        assertEquals(1L, result.getFirst().getSpuId());
        assertTrue(service.fill(List.of()).isEmpty());
    }
}
