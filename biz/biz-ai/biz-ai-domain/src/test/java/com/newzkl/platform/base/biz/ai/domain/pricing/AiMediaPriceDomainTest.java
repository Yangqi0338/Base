package com.newzkl.platform.base.biz.ai.domain.pricing;

import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiMediaPriceRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiMediaPriceDomainTest {

    @Test
    void savesMultiplePricesInOneCall() {
        AiMediaPriceRepository repository = mock(AiMediaPriceRepository.class);
        AiMediaPriceDomain domain = new AiMediaPriceDomain(repository);
        AiMediaPriceDTO scene = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE,
                Money.of("1.30"), Money.of("0.60"));
        AiMediaPriceDTO video = new AiMediaPriceDTO(AiEnum.MediaPriceCode.VIDEO_720P,
                Money.of("1.30"), Money.of("2.00"));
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
        AiMediaPriceDTO free = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE,
                Money.ZERO, Money.ZERO);
        when(repository.save(free)).thenReturn(1);

        domain.save(List.of(free));
        verify(repository).save(free);

        AiMediaPriceDTO negative = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE,
                Money.of("-0.01"), Money.ZERO);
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
}