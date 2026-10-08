package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiMediaPriceDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiMediaPriceDO;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceCode;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class AiMediaPriceRepositoryImplTest {

    @Test
    void initializesOnlyPrototypePriceRows() {
        AiMediaPriceDAO dao = mock(AiMediaPriceDAO.class);
        AiMediaPriceRepositoryImpl repository = new AiMediaPriceRepositoryImpl(dao);

        List<AiMediaPriceDTO> prices = repository.list();

        assertEquals(6, prices.size());
        assertEquals(AiMediaPriceCode.DETAIL_BALANCED, prices.getFirst().getCode());
        assertEquals(Money.of("0.40"), prices.getFirst().getModelCost());
        assertEquals(Money.of("0.60"), prices.getFirst().getUnitPrice());
        ArgumentCaptor<AiMediaPriceDO> captor = ArgumentCaptor.forClass(AiMediaPriceDO.class);
        verify(dao, times(6)).insert(captor.capture());
        assertEquals(6, captor.getAllValues().size());
    }
}
