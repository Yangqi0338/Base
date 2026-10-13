package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiMediaPriceDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiMediaPriceDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiMediaPriceRepositoryImplTest {

    @Test
    void listReturnsZeroForUnconfiguredTiersWithoutInserting() {
        AiMediaPriceDAO dao = mock(AiMediaPriceDAO.class);
        AiMediaPriceRepositoryImpl repository = new AiMediaPriceRepositoryImpl(dao);

        List<AiMediaPriceDTO> prices = repository.list();

        assertEquals(AiEnum.MediaPriceCode.values().length, prices.size());
        assertEquals(AiEnum.MediaPriceCode.SCENE, prices.getFirst().getCode());
        for (AiMediaPriceDTO price : prices) {
            assertEquals(Money.ZERO, price.getModelCost());
            assertEquals(Money.ZERO, price.getUnitPrice());
        }
        verify(dao, never()).insert(any(AiMediaPriceDO.class));
    }

    @Test
    void findReturnsNullWhenUnconfigured() {
        AiMediaPriceDAO dao = mock(AiMediaPriceDAO.class);
        AiMediaPriceRepositoryImpl repository = new AiMediaPriceRepositoryImpl(dao);

        assertNull(repository.find(AiEnum.MediaPriceCode.SCENE));
        verify(dao, never()).insert(any(AiMediaPriceDO.class));
    }

    @Test
    void saveInsertsWhenUnconfiguredAndUpdatesWhenConfigured() {
        AiMediaPriceDAO dao = mock(AiMediaPriceDAO.class);
        AiMediaPriceRepositoryImpl repository = new AiMediaPriceRepositoryImpl(dao);
        AiMediaPriceDTO price = new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE,
                Money.of("1.00"), Money.of("2.00"));

        when(dao.selectOne(any())).thenReturn(null);
        when(dao.insert(any(AiMediaPriceDO.class))).thenReturn(1);
        assertEquals(1, repository.save(price));
        verify(dao).insert(any(AiMediaPriceDO.class));

        AiMediaPriceDO existing = new AiMediaPriceDO();
        existing.setPriceCode(AiEnum.MediaPriceCode.SCENE.name());
        when(dao.selectOne(any())).thenReturn(existing);
        when(dao.update(any(AiMediaPriceDO.class), any())).thenReturn(1);
        assertEquals(1, repository.save(price));
        verify(dao).update(any(AiMediaPriceDO.class), any());
    }
}