package com.newzkl.platform.base.biz.order.model.vo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderSkuInfoTest {

    @Test
    void gettersSettersRoundTrip() {
        OrderSkuInfo info = new OrderSkuInfo();
        info.setId(2002L);
        info.setName("测试SKU");
        info.setImg("http://img/sku.png");
//        info.setWeight(1.5);
//        info.setVolume(0.02);
        info.setOutId("out-001");

        assertEquals(2002L, info.getId());
        assertEquals("测试SKU", info.getName());
        assertEquals("http://img/sku.png", info.getImg());
        assertEquals(1.5, info.getWeight());
        assertEquals(0.02, info.getVolume());
        assertEquals("out-001", info.getOutId());
    }
}
