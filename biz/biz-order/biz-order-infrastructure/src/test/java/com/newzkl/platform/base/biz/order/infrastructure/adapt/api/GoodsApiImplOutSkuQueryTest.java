package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 外部 SKU 查询条件测试
 *
 * <p>回调 skuId 是外部标识, 必须按 out_sku_id 查询, 不能转内部主键</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("外部 SKU 查询条件")
class GoodsApiImplOutSkuQueryTest {

    @Mock
    private ISpuFacade spuFacade;

    @InjectMocks
    private GoodsApiImpl goodsApi;

    @Test
    @DisplayName("按 out_sku_id 集合查询, 不写内部主键")
    void querySkuIdListByOutId_shouldUseOutSkuIdList() {
        when(spuFacade.skuVOList(any(SkuQuery.class))).thenReturn(List.of());

        goodsApi.querySkuIdListByOutId(List.of("4676630265118301171", "5153100808156102834"));

        ArgumentCaptor<SkuQuery> captor = ArgumentCaptor.forClass(SkuQuery.class);
        verify(spuFacade).skuVOList(captor.capture());
        SkuQuery query = captor.getValue();
        assertEquals(List.of("4676630265118301171", "5153100808156102834"), query.getOutSkuIdList());
        assertNull(query.getIdList());
    }

    @Test
    @DisplayName("非数字外部 SKU 不做 Long 解析")
    void querySkuIdListByOutId_nonNumeric_shouldNotParseLong() {
        when(spuFacade.skuVOList(any(SkuQuery.class))).thenReturn(List.of());

        assertDoesNotThrow(() -> goodsApi.querySkuIdListByOutId(List.of("OUT-SKU-A")));
    }
}
