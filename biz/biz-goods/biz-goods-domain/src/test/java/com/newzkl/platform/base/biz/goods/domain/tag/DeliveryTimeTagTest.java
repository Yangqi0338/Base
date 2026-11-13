package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum.DeliverTimeType;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DeliveryTimeTagTest {
    @Test
    void deriveMapsEveryConfiguredTypeToDeliveryDays() {
        SpuRepository goods = mock(SpuRepository.class);
        DeliveryTimeTagDomain domain = new DeliveryTimeTagDomain(goods);
        List<SpuDTO> spus = List.of(
                spu(1L, DeliverTimeType.DAY_LESS_1, null),
                spu(2L, DeliverTimeType.DAY_LESS_2, null),
                spu(3L, DeliverTimeType.DAY_LESS_3, null),
                spu(4L, DeliverTimeType.DAY_LESS_7, null),
                spu(10L, DeliverTimeType.DAY_MORE_7, 12),
                spu(11L, DeliverTimeType.DAY_MORE_7, 7),
                spu(12L, null, null));
        when(goods.listSelect(any())).thenReturn(spus);

        List<SpuTagDTO> tags = domain.derive(List.of(1L, 2L, 3L, 4L, 10L, 11L, 12L));
        Map<Long, Integer> actual = new HashMap<>();
        tags.forEach(tag -> actual.put(tag.getSpuId(), tag.getDeliveryDays()));

        assertEquals(6, actual.size());
        assertEquals(Integer.valueOf(1), actual.get(1L));
        assertEquals(Integer.valueOf(2), actual.get(2L));
        assertEquals(Integer.valueOf(3), actual.get(3L));
        assertEquals(Integer.valueOf(7), actual.get(4L));
        assertEquals(Integer.valueOf(12), actual.get(10L));
        assertTrue(actual.containsKey(11L));
        assertNull(actual.get(11L));
        assertFalse(actual.containsKey(12L));
        assertTrue(tags.stream().allMatch(tag -> tag.getTagCode() == SpuTagDefinition.DELIVERY_TIME));
    }

    private SpuDTO spu(Long id, DeliverTimeType type, Integer maxDays) {
        SpuDTO spu = new SpuDTO();
        spu.setId(id);
        spu.setDeliverTimeType(type);
        spu.setMaxDeliverDay(maxDays);
        return spu;
    }

    @Test
    void emptyInputDoesNotQuery() {
        SpuRepository goods = mock(SpuRepository.class);
        DeliveryTimeTagDomain domain = new DeliveryTimeTagDomain(goods);
        assertTrue(domain.derive(List.of()).isEmpty());
        verifyNoInteractions(goods);
    }

    @Test
    void currentViewChangesButSavedDeliveryDaysRemainHistorical() {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setTagCode(SpuTagDefinition.DELIVERY_TIME);
        tag.setDeliveryDays(10);
        SpuTagPolicy policy = new SpuTagPolicy();
        LocalDateTime now = LocalDateTime.now();
        List<DisplayTagVO> snapshots = policy.capture(List.of(tag), now);
        tag.setDeliveryDays(2);
        assertEquals(List.of(new DisplayTagVO("DELIVERY_TIME", 2)),
                policy.current(List.of(tag), Identity.MEMBER, now));
        assertEquals(List.of(new DisplayTagVO("DELIVERY_TIME", 10)),
                policy.historical(snapshots, Identity.MEMBER));
        tag.setDeliveryDays(-1);
        assertTrue(policy.capture(List.of(tag), now).isEmpty());
    }
}
