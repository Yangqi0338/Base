package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class HighMarginTagTest {
    private final SpuRepository goods = mock(SpuRepository.class);
    private final HighMarginTagDomain domain = new HighMarginTagDomain(goods);

    @Test
    void anySkuMeetingRateAndAmountHitsTheSpu() {
        when(goods.skuVOList(any())).thenReturn(List.of(
                sku(1L, "100", "80"),
                sku(1L, "100", "69"),
                sku(2L, "100", "75"),
                sku(3L, "100", "70")));

        List<SpuTagDTO> tags = domain.derive(List.of(1L, 2L, 3L));

        assertEquals(Set.of(1L, 3L), spuIds(tags));
        assertTrue(tags.stream().allMatch(tag -> tag.getTagCode() == SpuTagDefinition.HIGH_MARGIN));
        assertTrue(tags.stream().allMatch(tag -> tag.getDeliveryDays() == null));
    }

    @Test
    void boundaryRequiresRateAtLeastThirtyPercentAndProfitStrictlyAboveTwenty() {
        when(goods.skuVOList(any())).thenReturn(List.of(
                sku(1L, "100", "70.01"),
                sku(2L, "40", "20"),
                sku(3L, "100", "69.99"),
                sku(4L, "100", "70")));

        List<SpuTagDTO> tags = domain.derive(List.of(1L, 2L, 3L, 4L));

        assertEquals(Set.of(3L, 4L), spuIds(tags));
    }

    @Test
    void missingOrNonPositivePricesDoNotParticipate() {
        when(goods.skuVOList(any())).thenReturn(List.of(
                sku(1L, null, "10"),
                sku(2L, "100", null),
                sku(3L, "0", "0"),
                sku(4L, "-1", "-2")));

        assertTrue(domain.derive(List.of(1L, 2L, 3L, 4L)).isEmpty());
    }

    @Test
    void deduplicatesSpuIdsAndQueriesSkusOncePerBatch() {
        when(goods.skuVOList(any())).thenReturn(List.of(sku(1L, "100", "69"), sku(1L, "100", "69")));

        List<SpuTagDTO> tags = domain.derive(List.of(1L, 1L, 1L));

        assertEquals(List.of(1L), tags.stream().map(SpuTagDTO::getSpuId).toList());
        ArgumentCaptor<SkuQuery> captor = ArgumentCaptor.forClass(SkuQuery.class);
        verify(goods, times(1)).skuVOList(captor.capture());
        assertEquals(List.of(1L), captor.getValue().getSpuIdList());
    }

    @Test
    void emptyInputDoesNotQuery() {
        assertTrue(domain.derive(List.of()).isEmpty());
        verifyNoInteractions(goods);
    }

    private static Set<Long> spuIds(List<SpuTagDTO> tags) {
        return tags.stream().map(SpuTagDTO::getSpuId).collect(Collectors.toSet());
    }

    private SkuDTO sku(Long spuId, String unitPrice, String supplyPrice) {
        SkuDTO sku = new SkuDTO();
        sku.setSpuId(spuId);
        sku.setUnitPrice(money(unitPrice));
        sku.setSupplyPrice(money(supplyPrice));
        return sku;
    }

    private Money money(String yuan) {
        return yuan == null ? null : Money.of(yuan);
    }
}
