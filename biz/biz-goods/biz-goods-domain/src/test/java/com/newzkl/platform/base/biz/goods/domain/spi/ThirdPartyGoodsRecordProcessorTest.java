package com.newzkl.platform.base.biz.goods.domain.spi;

import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.stream.Stream;

import static com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class ThirdPartyGoodsRecordProcessorTest {

    @Test
    @SuppressWarnings("unchecked")
    void ambiguousSourceMustNotDispatchToFirstBean() {
        ObjectProvider<ThirdPartyGoodsStrategy> provider = mock(ObjectProvider.class);
        ThirdPartyGoodsStrategy first = mock(ThirdPartyGoodsStrategy.class);
        ThirdPartyGoodsStrategy second = mock(ThirdPartyGoodsStrategy.class);
        when(provider.stream()).thenReturn(Stream.of(first, second));
        when(first.supports(LE_TAI)).thenReturn(true);
        when(second.supports(LE_TAI)).thenReturn(true);
        var processor = new ThirdPartyGoodsRecordProcessor(provider, mock(ThirdPartyGoodsDomain.class));
        assertThrows(BusinessException.class, () -> processor.sync(LE_TAI, "123", "{}"));
        verify(first, never()).sync(any(), any(), any());
        verify(second, never()).sync(any(), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void selectsOnlyTheDirectSourceAndRejectsAmbiguousLegacyRefresh() {
        ObjectProvider<ThirdPartyGoodsStrategy> provider = mock(ObjectProvider.class);
        var hdh = mock(ThirdPartyGoodsStrategy.class);
        var platform = mock(ThirdPartyGoodsStrategy.class);
        when(platform.supports(LE_TAI)).thenReturn(true);
        when(provider.stream()).thenAnswer(invocation -> Stream.of(hdh, platform));
        var processor = new ThirdPartyGoodsRecordProcessor(provider, mock(ThirdPartyGoodsDomain.class));
        assertSame(platform, processor.requireStrategy(LE_TAI));
        assertThrows(BusinessException.class, () -> processor.requireStrategy(null));
        when(provider.stream()).thenAnswer(invocation -> Stream.of(hdh));
        assertSame(hdh, processor.requireStrategy(null));
        assertThrows(BusinessException.class, () -> processor.sync(LE_TAI, "123", "{}"));
        assertThrows(BusinessException.class, () -> processor.sync(null, "123", "{}"));
        assertThrows(BusinessException.class, () -> processor.requireStrategy(LE_TAI));
    }
}
