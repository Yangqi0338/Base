package com.newzkl.platform.base.biz.goods.action.controller;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.PalletSelectCommand;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 货盘列表与详情回传选品的请求契约
 */
class PalletSelectCommandTest {
    private final ObjectMapper mapper = new ObjectMapper().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    @Test
    void readsFlatSelection() throws Exception {
        var command = mapper.readValue("""
                {"outSpuId":"881081351849541","video":["a","b"]}
                """, PalletSelectCommand.class);
        var product = command.product();
        assertEquals(List.of("a", "b"), command.videos());
        assertEquals("881081351849541", product.getOutSpuId());
    }

    @Test
    void readsNestedSelection() throws Exception {
        var command = mapper.readValue("""
                {"spu":{"outSpuId":"881081351849541","video":[],"paramAttributeList":[{"name":"color","value":"red"}],"platformType":"LE_TAI"},
                 "skuList":[{"outSkuId":"123"}]}
                """, PalletSelectCommand.class);
        var product = command.product();
        assertEquals("881081351849541", product.getOutSpuId());
        assertEquals(List.of(), command.videos());
        assertEquals("red", product.getSpuParamAttributeList().getFirst().getValue());
        assertEquals("123", product.getSkuList().getFirst().getOutSkuId());
    }

    @Test
    void readsLegacyVideoString() throws Exception {
        var command = mapper.readValue("""
                {"video":"a,b"}
                """, PalletSelectCommand.class);
        assertEquals(List.of("a", "b"), command.videos());
    }

    @Test
    void preservesCommasInArrayUrls() throws Exception {
        var command = mapper.readValue("""
                {"video":["https://example.com/a,b"]}
                """, PalletSelectCommand.class);
        assertEquals(List.of("https://example.com/a,b"), command.videos());
    }
}
