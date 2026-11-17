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
    void repeatingOneTagAndRemovingItDoesNotAffectOtherTags() {
        when(goods.detail(10001L)).thenReturn(new SpuDTO());
        domain.maintain(tag(SpuTagDefinition.HOT_SALE), true);
        domain.maintain(tag(SpuTagDefinition.HOT_SALE), true);
        domain.maintain(tag(SpuTagDefinition.CHAIN_EVIDENCE), true);
        assertEquals(2, domain.list(List.of(10001L)).size());
        domain.maintain(tag(SpuTagDefinition.HOT_SALE), false);
        assertEquals(List.of(SpuTagDefinition.CHAIN_EVIDENCE), domain.list(List.of(10001L)).stream()
                .map(SpuTagDTO::getTagCode).toList());
        domain.maintain(tag(SpuTagDefinition.HOT_SALE), true);
        assertEquals(2, domain.list(List.of(10001L)).size());
    }

    @Test
    void rejectsInvalidIntervalsWithoutWriting() {
        SpuTagDTO invalid = tag(SpuTagDefinition.HOT_SALE);
        invalid.setEffectiveTime(LocalDateTime.of(2026, 11, 13, 12, 0));
        invalid.setExpireTime(invalid.getEffectiveTime());
        assertThrows(BusinessException.class, () -> domain.maintain(invalid, true));
        assertTrue(domain.list(List.of(10001L)).isEmpty());
    }

    @Test
    void rejectsMissingGoods() {
        assertThrows(BusinessException.class, () -> domain.maintain(tag(SpuTagDefinition.HOT_SALE), true));
    }

    @Test
    void rejectsDerivedTagsAndDeliveryDaysOnPersistedTags() {
        when(goods.detail(10001L)).thenReturn(new SpuDTO());
        assertThrows(BusinessException.class, () -> domain.maintain(tag(SpuTagDefinition.DELIVERY_TIME), true));
        assertThrows(BusinessException.class, () -> domain.maintain(tag(SpuTagDefinition.SHORT_VIDEO), true));
        assertThrows(BusinessException.class, () -> domain.maintain(tag(SpuTagDefinition.HIGH_MARGIN), true));
        assertThrows(BusinessException.class, () -> domain.maintain(tag(SpuTagDefinition.NEW_PRODUCT), true));
        SpuTagDTO withDays = tag(SpuTagDefinition.HOT_SALE);
        withDays.setDeliveryDays(3);
        assertThrows(BusinessException.class, () -> domain.maintain(withDays, true));
        assertTrue(domain.list(List.of(10001L)).isEmpty());
    }

    @Test
    void emptyQueryDoesNotBecomeAnUnrestrictedRead() {
        assertTrue(domain.list(List.of()).isEmpty());
    }

    private SpuTagDTO tag(SpuTagDefinition definition) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(10001L);
        tag.setTagCode(definition);
        return tag;
    }

    private static class MemoryRepository implements SpuTagRepository {
        private final Map<String, SpuTagDTO> data = new LinkedHashMap<>();
        public void upsert(SpuTagDTO tag) { data.put(tag.getSpuId() + ":" + tag.getTagCode(), tag); }
        public void remove(Long id, SpuTagDefinition code) { data.remove(id + ":" + code); }
        public List<SpuTagDTO> list(List<Long> ids) {
            return data.values().stream().filter(t -> ids.contains(t.getSpuId())).toList();
        }
    }
}
