package com.newzkl.platform.base.biz.ai.domain.product;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi;
import com.newzkl.platform.base.biz.ai.model.event.AiTaskFinishEvent;
import com.newzkl.platform.base.biz.ai.model.product.AiProductParamVO;
import com.newzkl.platform.base.biz.ai.model.product.AiProductSubtitleParamsRes;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiProductDomainTest {

    @Test
    void generateTitlesParsesJsonTitlesAndPassesImageUrls() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"titles\":[\"纯棉短袖T恤\",\"夏季透气圆领T恤\",\"宽松百搭白色T恤\"]}", "STOP", null));
        AiGenerateEventApi eventApi = mock(AiGenerateEventApi.class);
        AiProductDomain domain = new AiProductDomain(gateway, eventApi);

        List<String> titles = domain.generateTitles(9L, null,
                List.of("https://oss/a.jpg", "https://oss/b.png"), "夏季清凉");

        assertEquals(List.of("纯棉短袖T恤", "夏季透气圆领T恤", "宽松百搭白色T恤"), titles);
        ArgumentCaptor<AiChatRequest> captor = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(gateway).complete(captor.capture());
        assertEquals(List.of("https://oss/a.jpg", "https://oss/b.png"), captor.getValue().imageUrls());
        assertNull(captor.getValue().model());
        ArgumentCaptor<AiTaskFinishEvent> finishCaptor = ArgumentCaptor.forClass(AiTaskFinishEvent.class);
        verify(eventApi).publishFinish(finishCaptor.capture());
        AiTaskFinishEvent finish = finishCaptor.getValue();
        assertEquals(9L, finish.getAccountId());
        assertEquals(AiTaskFinishEvent.SCENE_TITLE, finish.getScene());
        assertEquals(3, finish.getQuantity());
        assertNull(finish.getSpuId());
        assertNotNull(finish.getTaskNo());
        assertNotNull(finish.getFinishTime());
    }

    @Test
    void generateTitlesPublishesSpuIdAndReturnedTitleCount() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"titles\":[\"纯棉短袖T恤\",\"夏季透气圆领T恤\",\"宽松百搭白色T恤\"]}", "STOP", null));
        AiGenerateEventApi eventApi = mock(AiGenerateEventApi.class);
        AiProductDomain domain = new AiProductDomain(gateway, eventApi);

        domain.generateTitles(9L, 4234L, List.of("https://oss/a.jpg"), "夏季清凉");

        ArgumentCaptor<AiTaskFinishEvent> finishCaptor = ArgumentCaptor.forClass(AiTaskFinishEvent.class);
        verify(eventApi).publishFinish(finishCaptor.capture());
        AiTaskFinishEvent finish = finishCaptor.getValue();
        assertEquals(4234L, finish.getSpuId());
        assertEquals(3, finish.getQuantity());
    }

    @Test
    void generateTitlesDeduplicatesAndKeepsFirstThree() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk("""
                ```json
                {"titles":["纯棉T恤","纯棉T恤","透气圆领T恤","宽松百搭T恤"]}
                ```
                """, "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        List<String> titles = domain.generateTitles(9L, null, List.of("https://oss/a.jpg"), null);

        assertEquals(List.of("纯棉T恤", "透气圆领T恤", "宽松百搭T恤"), titles);
    }

    @Test
    void generateTitlesFallsBackToLinesWhenJsonMissing() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk("""
                1. 纯棉短袖T恤
                2. 夏季透气圆领T恤
                3. 宽松百搭白色T恤
                """, "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        List<String> titles = domain.generateTitles(9L, null, List.of("https://oss/a.jpg"), "");

        assertEquals(List.of("纯棉短袖T恤", "夏季透气圆领T恤", "宽松百搭白色T恤"), titles);
    }

    @Test
    void generateTitlesThrowsWhenTitlesInsufficient() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"titles\":[\"纯棉短袖T恤\",\"夏季透气圆领T恤\"]}", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        assertThrows(BusinessException.class, () -> domain.generateTitles(9L, null,
                List.of("https://oss/a.jpg"), null));
    }

    @Test
    void generateTitlesThrowsWhenGatewayFails() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenThrow(new IllegalStateException("timeout"));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        assertThrows(BusinessException.class, () -> domain.generateTitles(9L, null,
                List.of("https://oss/a.jpg"), null));
    }

    @Test
    void generateSubtitleAndParamsParsesJsonAndKeepsProductImagesFirst() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk("""
                ```json
                {"subTitle":"纯棉透气宽松百搭","params":[{"name":"产地","value":"中国"},{"name":"材质","value":"100%棉"}]}
                ```
                """, "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        AiProductSubtitleParamsRes res = domain.generateParams(
                List.of("https://oss/p1.jpg", "https://oss/p2.jpg"),
                List.of("https://oss/t1.jpg"), "纯棉短袖T恤");

        assertEquals("纯棉透气宽松百搭", res.getSubTitle());
        assertEquals(List.of(new AiProductParamVO("产地", "中国"), new AiProductParamVO("材质", "100%棉")),
                res.getParams());
        ArgumentCaptor<AiChatRequest> captor = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(gateway).complete(captor.capture());
        assertEquals(List.of("https://oss/p1.jpg", "https://oss/p2.jpg", "https://oss/t1.jpg"),
                captor.getValue().imageUrls());
        assertNull(captor.getValue().model());
    }

    @Test
    void generateSubtitleAndParamsReturnsEmptyWhenModelHasNoInfo() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"subTitle\":\"\",\"params\":[]}", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        AiProductSubtitleParamsRes res = domain.generateParams(
                List.of("https://oss/a.jpg"), null, "商品");

        assertEquals("", res.getSubTitle());
        assertTrue(res.getParams().isEmpty());
    }

    @Test
    void generateSubtitleAndParamsReturnsEmptyOnRefusalText() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "抱歉，无法从图片与主标题中确认有效的商品信息。", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        AiProductSubtitleParamsRes res = domain.generateParams(
                List.of("https://oss/a.jpg"), null, "商品");

        assertEquals("", res.getSubTitle());
        assertTrue(res.getParams().isEmpty());
    }

    @Test
    void generateSubtitleAndParamsDropsPlaceholdersDuplicatesAndCapsCount() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk("""
                {"subTitle":"纯棉透气宽松百搭","params":[
                {"name":"材质","value":"棉"},
                {"name":"材质","value":"涤纶"},
                {"name":"产地","value":"未知"},
                {"name":"风格","value":"不详"},
                {"name":"品牌","value":""},
                {"name":"参数1","value":"值1"},
                {"name":"参数2","value":"值2"},
                {"name":"参数3","value":"值3"},
                {"name":"参数4","value":"值4"},
                {"name":"参数5","value":"值5"},
                {"name":"参数6","value":"值6"},
                {"name":"参数7","value":"值7"},
                {"name":"参数8","value":"值8"},
                {"name":"参数9","value":"值9"},
                {"name":"参数10","value":"值10"}]}
                """, "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        AiProductSubtitleParamsRes res = domain.generateParams(
                List.of("https://oss/a.jpg"), List.of(), "纯棉短袖T恤");

        assertEquals("纯棉透气宽松百搭", res.getSubTitle());
        assertEquals(10, res.getParams().size());
        assertEquals(new AiProductParamVO("材质", "棉"), res.getParams().get(0));
    }

    @Test
    void generateSubtitleAndParamsFallsBackToLines() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk("""
                纯棉透气宽松百搭
                产地：中国
                材质: 100%棉
                """, "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        AiProductSubtitleParamsRes res = domain.generateParams(
                List.of("https://oss/a.jpg"), null, "纯棉短袖T恤");

        assertEquals("纯棉透气宽松百搭", res.getSubTitle());
        assertEquals(List.of(new AiProductParamVO("产地", "中国"), new AiProductParamVO("材质", "100%棉")),
                res.getParams());
    }

    @Test
    void generateSubtitleAndParamsThrowsWhenGatewayFails() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenThrow(new IllegalStateException("timeout"));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        assertThrows(BusinessException.class, () -> domain.generateParams(
                List.of("https://oss/a.jpg"), null, "纯棉短袖T恤"));
    }

    @Test
    void generateSellingPointsParsesJsonAndPassesImagesAndTitle() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"sellingPoints\":[\"纯棉透气\",\"宽松百搭\",\"不易起球\"]}", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        List<String> points = domain.generateSellingPoints(
                List.of("https://oss/a.jpg", "https://oss/b.png"), "纯棉短袖T恤");

        assertEquals(List.of("纯棉透气", "宽松百搭", "不易起球"), points);
        ArgumentCaptor<AiChatRequest> captor = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(gateway).complete(captor.capture());
        assertEquals(List.of("https://oss/a.jpg", "https://oss/b.png"), captor.getValue().imageUrls());
        assertTrue(captor.getValue().messages().get(1).content().contains("纯棉短袖T恤"));
        assertNull(captor.getValue().model());
    }

    @Test
    void generateSellingPointsAcceptsMissingTitle() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"sellingPoints\":[\"纯棉透气\"]}", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        List<String> points = domain.generateSellingPoints(List.of("https://oss/a.jpg"), null);

        assertEquals(List.of("纯棉透气"), points);
        ArgumentCaptor<AiChatRequest> captor = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(gateway).complete(captor.capture());
        assertTrue(captor.getValue().messages().get(1).content().contains("未提供"));
    }

    @Test
    void generateSellingPointsFallsBackToLinesWhenJsonMissing() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk("""
                1. 纯棉透气
                2. "宽松百搭",
                3. 不易起球
                """, "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        List<String> points = domain.generateSellingPoints(List.of("https://oss/a.jpg"), "纯棉短袖T恤");

        assertEquals(List.of("纯棉透气", "宽松百搭", "不易起球"), points);
    }

    @Test
    void generateSellingPointsDropsOverlongDuplicateAndExcessItems() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk("""
                {"sellingPoints":["纯棉透气","纯棉透气","纯棉透气亲肤舒适柔软不起球","宽松百搭",
                "不易起球","吸湿排汗","亲肤柔软","四季可穿"]}
                """, "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        List<String> points = domain.generateSellingPoints(List.of("https://oss/a.jpg"), "纯棉短袖T恤");

        assertEquals(List.of("纯棉透气", "宽松百搭", "不易起球", "吸湿排汗", "亲肤柔软"), points);
    }

    @Test
    void generateSellingPointsReturnsEmptyWhenModelHasNoInfo() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"sellingPoints\":[]}", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        List<String> points = domain.generateSellingPoints(List.of("https://oss/a.jpg"), "商品");

        assertTrue(points.isEmpty());
    }

    @Test
    void generateSellingPointsReturnsEmptyOnRefusalText() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "抱歉，无法从图片中确认有效的商品卖点。", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        List<String> points = domain.generateSellingPoints(List.of("https://oss/a.jpg"), "商品");

        assertTrue(points.isEmpty());
    }

    @Test
    void generateSellingPointsThrowsWhenGatewayFails() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenThrow(new IllegalStateException("timeout"));
        AiProductDomain domain = new AiProductDomain(gateway, mock(AiGenerateEventApi.class));

        assertThrows(BusinessException.class, () -> domain.generateSellingPoints(
                List.of("https://oss/a.jpg"), "纯棉短袖T恤"));
    }
}
