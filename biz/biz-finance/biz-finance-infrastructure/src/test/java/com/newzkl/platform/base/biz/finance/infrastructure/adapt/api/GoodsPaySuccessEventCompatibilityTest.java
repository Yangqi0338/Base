package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import lombok.Data;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 支付成功事件负载兼容性测试
 *
 * <p>事件新增 skuOrderList 后, 只声明部分字段的既有消费方仍能反序列化</p>
 */
@DisplayName("支付成功事件负载兼容性")
class GoodsPaySuccessEventCompatibilityTest {

    @Test
    @DisplayName("未知字段不影响既有消费方反序列化")
    void enrichedEventJson_shouldDeserializeIntoSubsetEvent() {
        SkuOrderMessageVO item = new SkuOrderMessageVO();
        item.setSpuId(11L);
        item.setSkuId(22L);
        item.setCount(3);
        item.setStoreId(33L);
        GoodsPaySuccessEvent event = new GoodsPaySuccessEvent();
        event.setOrderId(99L);
        event.setStoreId(33L);
        event.setSkuOrderList(List.of(item));

        String json = JSONUtil.toJsonStr(event);
        LegacyBiEvent legacy = JSONUtil.toBean(json, LegacyBiEvent.class);

        assertEquals(99L, legacy.getOrderId());
    }

    /**
     * 既有 BI 消费方负载子集: 不声明 skuOrderList
     */
    @Data
    static class LegacyBiEvent {
        private Long orderId;
    }
}
