package com.newzkl.platform.base.biz.goods.domain.spu.service.impl;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code SpuVO} 总库存计算 getter 测试
 *
 * <p>总库存无独立字段, 按 skuList 各 SKU 库存求和</p>
 *
 * @author KC
 */
@DisplayName("SPU 总库存计算")
class SpuVOStockTest {

    @Test
    @DisplayName("多 SKU 库存求和")
    void shouldSumSkuStock() {
        SpuVO spu = new SpuVO();
        spu.setSkuList(List.of(sku(5), sku(7)));

        assertEquals(12, spu.getStock().intValue());
    }

    @Test
    @DisplayName("SKU 库存为空按 0 计")
    void shouldTreatNullStockAsZero() {
        SpuVO spu = new SpuVO();
        spu.setSkuList(List.of(sku(5), sku(null)));

        assertEquals(5, spu.getStock().intValue());
    }

    @Test
    @DisplayName("空 SKU 列表总库存为 0")
    void shouldReturnZeroWhenEmptySkuList() {
        SpuVO spu = new SpuVO();
        spu.setSkuList(new ArrayList<>());

        assertEquals(0, spu.getStock().intValue());
    }

    @Test
    @DisplayName("SKU 列表为 null 总库存为 0")
    void shouldReturnZeroWhenNullSkuList() {
        SpuVO spu = new SpuVO();

        assertEquals(0, spu.getStock().intValue());
    }

    private static SkuVO sku(Integer stock) {
        SkuVO sku = new SkuVO();
        sku.setStock(stock);
        return sku;
    }
}