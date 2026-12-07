package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.MaterialVideoApi;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * SPU 状态分组计数领域测试
 */
class SpuDomainImplStateCountTest {

    private final SpuRepository spuRepository = mock(SpuRepository.class);
    private SpuDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new SpuDomainImpl(spuRepository, mock(SpuCategoryRepository.class), mock(BrandRepository.class),
                mock(EventApi.class), mock(DistributionApi.class), mock(AccountBriefApi.class),
                mock(MaterialVideoApi.class), mock(DictApi.class), null, SpuDomainImplTestSupport.spuAssembler());
    }

    @Test
    void returnsEveryStateInEnumOrderAndFillsMissingCounts() throws Exception {
        Map<SpuEnum.State, Long> counts = new EnumMap<>(SpuEnum.State.class);
        counts.put(SpuEnum.State.INIT, 2L);
        counts.put(SpuEnum.State.SALE, 3L);
        counts.put(SpuEnum.State.DOWN, 1L);
        when(repositoryCountMethod().invoke(spuRepository, 7L)).thenReturn(counts);

        Object result = domainCountMethod().invoke(domain, 7L);

        List<?> items = (List<?>) result;
        assertThat(items).hasSize(5);
        assertThat(items).extracting(item -> invokeGetter(item, "getState"))
                .containsExactly(SpuEnum.State.INIT, SpuEnum.State.STORE, SpuEnum.State.PLATFORM_DOWN,
                        SpuEnum.State.SALE, SpuEnum.State.DOWN);
        assertThat(items).extracting(item -> invokeGetter(item, "getCount"))
                .containsExactly(2L, 0L, 0L, 3L, 1L);
    }

    @Test
    void emptyRepositoryResultReturnsFiveZeroCounts() throws Exception {
        when(repositoryCountMethod().invoke(spuRepository, 7L)).thenReturn(Map.of());

        Object result = domainCountMethod().invoke(domain, 7L);

        assertThat((List<?>) result).extracting(item -> invokeGetter(item, "getCount"))
                .containsExactly(0L, 0L, 0L, 0L, 0L);
    }

    @Test
    void nullAccountIsRejected() {
        assertThatThrownBy(() -> domainCountMethod().invoke(domain, (Object) null))
                .hasCauseInstanceOf(BusinessException.class)
                .rootCause().hasMessageContaining("SPU 状态统计必须指定账号");
    }

    private static Method domainCountMethod() {
        return Arrays.stream(SpuDomain.class.getMethods())
                .filter(method -> method.getName().equals("spuStateCounts"))
                .findFirst().orElseThrow(() -> new AssertionError("缺少 SPU 状态统计领域能力"));
    }

    private static Method repositoryCountMethod() {
        return Arrays.stream(SpuRepository.class.getMethods())
                .filter(method -> method.getName().equals("stateCountMap"))
                .findFirst().orElseThrow(() -> new AssertionError("缺少 SPU 状态分组仓储能力"));
    }

    private static Object invokeGetter(Object target, String name) {
        try {
            return target.getClass().getMethod(name).invoke(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
