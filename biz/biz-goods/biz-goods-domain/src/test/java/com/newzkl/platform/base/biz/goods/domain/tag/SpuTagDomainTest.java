package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.tag.*;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpuTagDomainTest {
    private final MemoryRepository repository = new MemoryRepository();
    private final SpuRepository goods = mock(SpuRepository.class);
    private final SpuTagDomain domain = new SpuTagDomainImpl(repository, goods);

    @Test
    void batchMaintainWritesAllHitsWithOneSpuQuery() {
        when(goods.listSelect(any())).thenReturn(List.of(spu(10001L), spu(10002L)));
        SpuTagDTO first = tag(SpuTagDefinition.HOT_SALE);
        SpuTagDTO second = tag(SpuTagDefinition.HOT_SALE);
        second.setSpuId(10002L);

        domain.maintainBatch(List.of(first, second));

        assertEquals(2, domain.listByCodes(List.of(SpuTagDefinition.HOT_SALE)).size());
        verify(goods, times(1)).listSelect(any());
    }

    @Test
    void batchMaintainValidatesAllSpuBeforeWriting() {
        when(goods.listSelect(any())).thenReturn(List.of(spu(10001L)));
        SpuTagDTO first = tag(SpuTagDefinition.HOT_SALE);
        SpuTagDTO second = tag(SpuTagDefinition.HOT_SALE);
        second.setSpuId(10002L);

        assertThrows(BusinessException.class, () -> domain.maintainBatch(List.of(first, second)));
        assertTrue(domain.list(List.of(10001L)).isEmpty());
    }

    @Test
    void removeBatchOnlyRemovesTargetCode() {
        when(goods.listSelect(any())).thenReturn(List.of(spu(10001L)));
        domain.maintainBatch(List.of(tag(SpuTagDefinition.HOT_SALE), tag(SpuTagDefinition.CHAIN_EVIDENCE)));
        assertEquals(2, domain.list(List.of(10001L)).size());

        domain.removeBatch(SpuTagDefinition.HOT_SALE, List.of(10001L));

        assertEquals(List.of(SpuTagDefinition.CHAIN_EVIDENCE), domain.list(List.of(10001L)).stream()
                .map(SpuTagDTO::getTagCode).toList());
    }

    @Test
    void rejectsInvalidIntervalsWithoutWriting() {
        SpuTagDTO invalid = tag(SpuTagDefinition.HOT_SALE);
        invalid.setExpireTime(invalid.getEffectiveTime());
        assertThrows(BusinessException.class, () -> domain.maintainBatch(List.of(invalid)));
        assertTrue(domain.list(List.of(10001L)).isEmpty());
    }

    @Test
    void rejectsMissingGoods() {
        when(goods.listSelect(any())).thenReturn(List.of());
        assertThrows(BusinessException.class, () -> domain.maintainBatch(List.of(tag(SpuTagDefinition.HOT_SALE))));
    }

    @Test
    void rejectsDerivedTagsAndDeliveryDaysOnPersistedTags() {
        when(goods.listSelect(any())).thenReturn(List.of(spu(10001L)));
        assertThrows(BusinessException.class,
                () -> domain.maintainBatch(List.of(tag(SpuTagDefinition.DELIVERY_TIME))));
        assertThrows(BusinessException.class,
                () -> domain.maintainBatch(List.of(tag(SpuTagDefinition.SHORT_VIDEO))));
        assertThrows(BusinessException.class,
                () -> domain.maintainBatch(List.of(tag(SpuTagDefinition.HIGH_MARGIN))));
        assertThrows(BusinessException.class,
                () -> domain.maintainBatch(List.of(tag(SpuTagDefinition.NEW_PRODUCT))));
        SpuTagDTO withDays = tag(SpuTagDefinition.HOT_SALE);
        withDays.setDeliveryDays(3);
        assertThrows(BusinessException.class, () -> domain.maintainBatch(List.of(withDays)));
        assertTrue(domain.list(List.of(10001L)).isEmpty());
    }

    @Test
    void emptyQueryDoesNotBecomeAnUnrestrictedRead() {
        assertTrue(domain.list(List.of()).isEmpty());
    }

    private SpuDTO spu(Long id) {
        SpuDTO spu = new SpuDTO();
        spu.setId(id);
        return spu;
    }

    private SpuTagDTO tag(SpuTagDefinition definition) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(10001L);
        tag.setTagCode(definition);
        tag.setEffectiveTime(LocalDateTime.of(2026, 11, 18, 0, 0));
        tag.setExpireTime(LocalDateTime.of(2026, 11, 20, 0, 0));
        return tag;
    }

    private static class MemoryRepository implements SpuTagRepository {
        private final Map<String, SpuTagDTO> data = new LinkedHashMap<>();
        public void upsertBatch(List<SpuTagDTO> tags) {
            tags.forEach(tag -> data.put(tag.getSpuId() + ":" + tag.getTagCode(), tag));
        }
        public List<SpuTagDTO> list(List<Long> ids) {
            return data.values().stream().filter(t -> ids.contains(t.getSpuId())).toList();
        }
        public List<SpuTagDTO> listByCodes(List<SpuTagDefinition> codes) {
            return data.values().stream().filter(t -> codes.contains(t.getTagCode())).toList();
        }
        public void removeBatch(SpuTagDefinition code, List<Long> ids) {
            ids.forEach(id -> data.remove(id + ":" + code));
        }
    }
}
