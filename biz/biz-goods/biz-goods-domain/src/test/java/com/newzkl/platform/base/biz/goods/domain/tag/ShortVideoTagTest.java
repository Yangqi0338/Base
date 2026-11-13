package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShortVideoTagTest {
    private final MaterialVideoApi api = mock(MaterialVideoApi.class);
    private final ShortVideoTagDomain domain = new ShortVideoTagDomain(api);

    @Test
    void deriveMapsRelationHits() {
        when(api.spuIdsWithVideos(List.of(1L, 2L, 2L))).thenReturn(List.of(2L));
        List<SpuTagDTO> tags = domain.derive(List.of(1L, 2L, 2L));
        assertEquals(1, tags.size());
        assertEquals(2L, tags.getFirst().getSpuId());
        assertEquals(SpuTagDefinition.SHORT_VIDEO, tags.getFirst().getTagCode());
    }

    @Test
    void emptyInputDoesNotQuery() {
        assertTrue(domain.derive(List.of()).isEmpty());
        verifyNoInteractions(api);
    }
}
