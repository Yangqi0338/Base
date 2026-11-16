package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.FreightTemplateApi;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FreeShippingTagTest {
    private final SpuRepository goods = mock(SpuRepository.class);
    private final FreightTemplateApi freightTemplateApi = mock(FreightTemplateApi.class);
    private final FreeShippingTagDomain domain = new FreeShippingTagDomain(goods, freightTemplateApi);

    @Test
    void derivesOnlyFreePostTemplatesWithOneBatchQuery() {
        when(goods.listSelect(any())).thenReturn(List.of(
                spu(1L, 10L),
                spu(2L, 10L),
                spu(3L, 20L),
                spu(4L, null),
                spu(5L, 30L)));
        when(freightTemplateApi.mapByIds(argThat(this::isExpectedTemplateIds)))
                .thenReturn(Map.of(10L, template(CommonEnum.YesOrNo.YES), 20L, template(CommonEnum.YesOrNo.NO)));

        List<SpuTagDTO> tags = domain.derive(List.of(1L, 2L, 3L, 4L, 5L));

        assertEquals(Set.of(1L, 2L), tags.stream().map(SpuTagDTO::getSpuId).collect(java.util.stream.Collectors.toSet()));
        assertTrue(tags.stream().allMatch(tag -> tag.getTagCode() == SpuTagDefinition.FREE_SHIPPING));
        verify(freightTemplateApi, times(1)).mapByIds(any());
    }

    @Test
    void missingOrNullFreePostIsNotHit() {
        when(goods.listSelect(any())).thenReturn(List.of(spu(1L, 10L), spu(2L, 20L)));
        java.util.Map<Long, FreightTemplateInfo> templates = new java.util.HashMap<>();
        templates.put(10L, template(null));
        templates.put(20L, template(CommonEnum.YesOrNo.YES));
        when(freightTemplateApi.mapByIds(any())).thenReturn(templates);

        List<SpuTagDTO> tags = domain.derive(List.of(1L, 2L));

        assertEquals(List.of(2L), tags.stream().map(SpuTagDTO::getSpuId).toList());
    }

    @Test
    void emptyInputDoesNotQuery() {
        assertTrue(domain.derive(List.of()).isEmpty());
        verifyNoInteractions(goods, freightTemplateApi);
    }

    private boolean isExpectedTemplateIds(Collection<Long> ids) {
        return Set.copyOf(ids).equals(Set.of(10L, 20L, 30L)) && ids.size() == 3;
    }

    private SpuDTO spu(Long id, Long freightTemplateId) {
        SpuDTO spu = new SpuDTO();
        spu.setId(id);
        spu.setFreightTemplateId(freightTemplateId);
        return spu;
    }

    private FreightTemplateInfo template(CommonEnum.YesOrNo freePost) {
        FreightTemplateInfo template = new FreightTemplateInfo();
        template.setFreePost(freePost);
        return template;
    }
}
