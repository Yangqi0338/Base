package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SkuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * SPU 状态分组计数仓储测试
 */
class SpuRepositoryImplStateCountTest {

    private final SpuDAO spuDAO = mock(SpuDAO.class);
    private final SpuRepositoryImpl repository = new SpuRepositoryImpl(spuDAO, mock(SkuDAO.class));

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void selectsOneAccountGroupedByStateAndConvertsRows() throws Exception {
        when(spuDAO.selectMaps(any())).thenReturn(List.of(
                Map.of("state", -1, "total", 2),
                Map.of("state", 2, "total", 3L)));

        Object result = stateCountMethod().invoke(repository, 7L);

        assertThat((Map<SpuEnum.State, Long>) result)
                .containsExactlyInAnyOrderEntriesOf(Map.of(SpuEnum.State.INIT, 2L, SpuEnum.State.SALE, 3L));
        ArgumentCaptor<QueryWrapper> wrapper = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(spuDAO, times(1)).selectMaps(wrapper.capture());
        assertThat(wrapper.getValue().getSqlSelect()).contains("state", "COUNT(*) AS total");
        assertThat(wrapper.getValue().getSqlSegment()).contains("account_id =", "GROUP BY", "state");
        assertThat(wrapper.getValue().getParamNameValuePairs()).containsValue(7L);
    }

    @Test
    void emptyRowsReturnEmptyMap() throws Exception {
        when(spuDAO.selectMaps(any())).thenReturn(List.of());

        Object result = stateCountMethod().invoke(repository, 7L);

        assertThat((Map<?, ?>) result).isEmpty();
    }

    private static Method stateCountMethod() {
        return Arrays.stream(SpuRepository.class.getMethods())
                .filter(method -> method.getName().equals("stateCountMap"))
                .findFirst().orElseThrow(() -> new AssertionError("缺少 SPU 状态分组统计方法"));
    }
}
