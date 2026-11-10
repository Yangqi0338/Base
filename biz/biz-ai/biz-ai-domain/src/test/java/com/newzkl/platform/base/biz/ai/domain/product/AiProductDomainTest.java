package com.newzkl.platform.base.biz.ai.domain.product;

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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiProductDomainTest {

    @Test
    void generateTitlesParsesJsonTitlesAndPassesImageUrls() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"titles\":[\"纯棉短袖T恤\",\"夏季透气圆领T恤\",\"宽松百搭白色T恤\"]}", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway);

        List<String> titles = domain.generateTitles(List.of("https://oss/a.jpg", "https://oss/b.png"), "夏季清凉");

        assertEquals(List.of("纯棉短袖T恤", "夏季透气圆领T恤", "宽松百搭白色T恤"), titles);
        ArgumentCaptor<AiChatRequest> captor = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(gateway).complete(captor.capture());
        assertEquals(List.of("https://oss/a.jpg", "https://oss/b.png"), captor.getValue().imageUrls());
        assertNull(captor.getValue().model());
    }

    @Test
    void generateTitlesDeduplicatesAndKeepsFirstThree() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk("""
                ```json
                {"titles":["纯棉T恤","纯棉T恤","透气圆领T恤","宽松百搭T恤"]}
                ```
                """, "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway);

        List<String> titles = domain.generateTitles(List.of("https://oss/a.jpg"), null);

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
        AiProductDomain domain = new AiProductDomain(gateway);

        List<String> titles = domain.generateTitles(List.of("https://oss/a.jpg"), "");

        assertEquals(List.of("纯棉短袖T恤", "夏季透气圆领T恤", "宽松百搭白色T恤"), titles);
    }

    @Test
    void generateTitlesThrowsWhenTitlesInsufficient() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenReturn(new AiChatChunk(
                "{\"titles\":[\"纯棉短袖T恤\",\"夏季透气圆领T恤\"]}", "STOP", null));
        AiProductDomain domain = new AiProductDomain(gateway);

        assertThrows(BusinessException.class, () -> domain.generateTitles(List.of("https://oss/a.jpg"), null));
    }

    @Test
    void generateTitlesThrowsWhenGatewayFails() {
        AiChatGateway gateway = mock(AiChatGateway.class);
        when(gateway.complete(any())).thenThrow(new IllegalStateException("timeout"));
        AiProductDomain domain = new AiProductDomain(gateway);

        assertThrows(BusinessException.class, () -> domain.generateTitles(List.of("https://oss/a.jpg"), null));
    }
}
