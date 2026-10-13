package com.newzkl.platform.base.biz.ai.domain.pricing;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiMediaPriceRepository;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiMediaPriceDomainTest {

    @Test
    void updatesPriceWithoutComparingCostToSalePrice() {
        AiMediaPriceRepository repository = mock(AiMediaPriceRepository.class);
        AiMediaPriceDomain domain = new AiMediaPriceDomain(repository);
        AiMediaPriceDTO price = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE,
                Money.of("1.30"), Money.of("0.60"));
        when(repository.find(AiEnum.MediaPriceCode.SCENE)).thenReturn(price);
        when(repository.update(price)).thenReturn(1);

        domain.save(price);

        verify(repository).update(price);
    }

    @Test
    void acceptsZeroPriceAndRejectsNegativeCost() {
        AiMediaPriceRepository repository = mock(AiMediaPriceRepository.class);
        AiMediaPriceDomain domain = new AiMediaPriceDomain(repository);
        AiMediaPriceDTO free = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE,
                Money.ZERO, Money.ZERO);
        when(repository.find(AiEnum.MediaPriceCode.SCENE)).thenReturn(free);
        when(repository.update(free)).thenReturn(1);
        domain.save(free);
        verify(repository).update(free);

        AiMediaPriceDTO negative = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE,
                Money.of("-0.01"), Money.ZERO);
        assertThrows(PlatformException.class, () -> domain.save(negative));
    }

    @Test
    void rejectsMissingPrice() {
        AiMediaPriceDomain domain = new AiMediaPriceDomain(mock(AiMediaPriceRepository.class));
        assertThrows(PlatformException.class, () -> domain.requireConfigured(AiEnum.MediaPriceCode.SCENE));
    }
}
