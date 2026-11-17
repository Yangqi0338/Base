package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.config.GoodsTagProperties;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NewProductTagTest {
    private final SpuRepository goods = mock(SpuRepository.class);
    private final NewProductTagDomain domain = new NewProductTagDomain(goods);

    @AfterEach
    void resetPeriod() {
        GoodsTagProperties.newProductDays = 30;
    }

    @Test
    void onlyOnSaleWithinPeriodHits() {
        LocalDate today = LocalDate.now();
        when(goods.listSelect(any())).thenReturn(List.of(
                spu(1L, SpuEnum.State.SALE, today),
                spu(2L, SpuEnum.State.SALE, today.minusDays(29)),
                spu(3L, SpuEnum.State.SALE, today.minusDays(30)),
                spu(4L, SpuEnum.State.DOWN, today.minusDays(1)),
                spu(5L, SpuEnum.State.SALE, null)));

        List<SpuTagDTO> tags = domain.derive(List.of(1L, 2L, 3L, 4L, 5L));

        assertEquals(Set.of(1L, 2L), spuIds(tags));
        assertTrue(tags.stream().allMatch(tag -> tag.getTagCode() == SpuTagDefinition.NEW_PRODUCT));
        assertTrue(tags.stream().allMatch(tag -> tag.getDeliveryDays() == null));
    }

    @Test
    void periodComesFromPlatformConfig() {
        GoodsTagProperties.newProductDays = 7;
        LocalDate today = LocalDate.now();
        when(goods.listSelect(any())).thenReturn(List.of(
                spu(1L, SpuEnum.State.SALE, today.minusDays(6)),
                spu(2L, SpuEnum.State.SALE, today.minusDays(7))));

        assertEquals(List.of(1L), domain.derive(List.of(1L, 2L)).stream().map(SpuTagDTO::getSpuId).toList());
    }

    @Test
    void deduplicatesSpuIdsAndQueriesOncePerBatch() {
        when(goods.listSelect(any())).thenReturn(List.of(
                spu(1L, SpuEnum.State.SALE, LocalDate.now())));

        domain.derive(List.of(1L, 1L, 1L));

        ArgumentCaptor<com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery> captor =
                ArgumentCaptor.forClass(com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery.class);
        verify(goods, times(1)).listSelect(captor.capture());
        assertEquals(List.of(1L), captor.getValue().getIdList());
    }

    @Test
    void emptyInputDoesNotQuery() {
        assertTrue(domain.derive(List.of()).isEmpty());
        verifyNoInteractions(goods);
    }

    private static Set<Long> spuIds(List<SpuTagDTO> tags) {
        return tags.stream().map(SpuTagDTO::getSpuId).collect(Collectors.toSet());
    }

    private SpuDTO spu(Long id, SpuEnum.State state, LocalDate firstListDate) {
        SpuDTO spu = new SpuDTO();
        spu.setId(id);
        spu.setState(state);
        spu.setFirstListTime(firstListDate == null ? null : firstListDate.atStartOfDay());
        return spu;
    }
}
