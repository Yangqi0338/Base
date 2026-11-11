package com.newzkl.platform.base.biz.ai.domain.pricing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiMediaPriceRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceSaveReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 价格档位算力整值测试
 *
 * <p>算力口径为整值: 价格配置只接受非负整数</p>
 */
class AiMediaPriceDomainTest {

    @Test
    void savesMultiplePricesInOneCall() {
        AiMediaPriceRepository repository = mock(AiMediaPriceRepository.class);
        AiMediaPriceDomain domain = new AiMediaPriceDomain(repository);
        AiMediaPriceDTO scene = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE, 20L, 30L);
        AiMediaPriceDTO video = new AiMediaPriceDTO(AiEnum.MediaPriceCode.VIDEO_720P, 40L, 50L);
        when(repository.save(scene)).thenReturn(1);
        when(repository.save(video)).thenReturn(1);

        domain.save(List.of(scene, video));

        verify(repository).save(scene);
        verify(repository).save(video);
    }

    @Test
    void acceptsZeroPriceAndRejectsNegativeCost() {
        AiMediaPriceRepository repository = mock(AiMediaPriceRepository.class);
        AiMediaPriceDomain domain = new AiMediaPriceDomain(repository);
        AiMediaPriceDTO free = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE, 0L, 0L);
        when(repository.save(free)).thenReturn(1);

        domain.save(List.of(free));
        verify(repository).save(free);

        AiMediaPriceDTO negative = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE, -1L, 0L);
        assertThrows(BusinessException.class, () -> domain.save(List.of(negative)));
        verify(repository, never()).save(negative);
    }

    @Test
    void rejectsEmptyPrices() {
        AiMediaPriceDomain domain = new AiMediaPriceDomain(mock(AiMediaPriceRepository.class));
        assertThrows(BusinessException.class, () -> domain.save(List.of()));
    }

    @Test
    void rejectsMissingPrice() {
        AiMediaPriceDomain domain = new AiMediaPriceDomain(mock(AiMediaPriceRepository.class));
        assertThrows(PlatformException.class, () -> domain.requireConfigured(AiEnum.MediaPriceCode.SCENE));
    }

    @Test
    void parsesIntegerComputingPrice() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        AiMediaPriceSaveReq req = mapper.readValue(
                "{\"prices\":[{\"code\":\"SCENE\",\"modelCost\":20,\"unitPrice\":30}]}",
                AiMediaPriceSaveReq.class);

        AiMediaPriceDTO price = req.getPrices().getFirst();
        assertEquals(AiEnum.MediaPriceCode.SCENE, price.getCode());
        assertEquals(20L, price.getModelCost());
        assertEquals(30L, price.getUnitPrice());
    }
}
