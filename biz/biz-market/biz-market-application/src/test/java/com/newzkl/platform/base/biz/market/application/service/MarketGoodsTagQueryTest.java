package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.SupplierMarketGoodsRes;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class MarketGoodsTagQueryTest {
    @Test
    void failedBatchKeepsGoodsAndDoesNotQueryEmptyPage() {
        GoodsTagApi api = mock(GoodsTagApi.class);
        when(api.current(anyList(), any())).thenThrow(new IllegalStateException("injected read failure"));
        GoodsRelationListVO row = new GoodsRelationListVO();
        row.setGoodsId(8L);
        MarketGoodsTagService service = new MarketGoodsTagService(api);
        service.fill(List.of(row, row));
        service.fill(List.of());
        assertEquals(8L, row.getGoodsId());
        assertTrue(row.getTags().isEmpty());
        verify(api).current(eq(List.of(8L)), any());
    }

    @Test
    void returnsOnlyAuthorizedBatchResultsAndKeepsOriginalGoodsFields() {
        GoodsTagApi dependency = mock(GoodsTagApi.class);
        DisplayTagVO visible = new DisplayTagVO("NEW_PRODUCT", null);
        when(dependency.current(eq(List.of(1L)), any()))
                .thenReturn(List.of(new SpuTagsVO(1L, List.of(visible))));
        GoodsRelationListVO row = new GoodsRelationListVO();
        row.setGoodsId(1L);
        MarketGoodsTagService service = new MarketGoodsTagService(dependency);
        List<GoodsRelationListVO> result = service.fill(List.of(row));
        assertEquals(List.of(visible), result.getFirst().getTags());
        assertEquals(1L, result.getFirst().getGoodsId());
        assertTrue(service.fill(List.of()).isEmpty());
    }
    @Test
    void enrichesSupplierResponseUsingTheSharedTagReader() {
        GoodsTagApi api = mock(GoodsTagApi.class);
        DisplayTagVO visible = new DisplayTagVO("NEW_PRODUCT", null);
        when(api.current(eq(List.of(8L)), any())).thenReturn(List.of(new SpuTagsVO(8L, List.of(visible))));
        SupplierMarketGoodsRes row = new SupplierMarketGoodsRes();
        row.setGoodsId(8L);
        Page<SupplierMarketGoodsRes> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(row));

        assertSame(page, new MarketGoodsTagService(api).fill(page));
        assertEquals(List.of(visible), row.getTags());
    }
}
