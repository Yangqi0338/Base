package com.newzkl.platform.base.common.core.ai.spring;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class QwenImageGatewayTest {

    private static final String BASE_URL = "https://example.com";

    private static final String IMAGE_URL = "https://img.example.com/a.png";

    private MockRestServiceServer server;

    private QwenImageGateway gateway;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        gateway = new QwenImageGateway(builder.build(), "default-model", "1024x1024");
    }

    @Test
    void generateSendsExpectedBody() {
        server.expect(requestTo(BASE_URL + "/images/generations"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json(
                        "{\"model\":\"m1\",\"prompt\":\"画一只猫\",\"size\":\"512x512\",\"n\":1}", true))
                .andRespond(withSuccess("{\"data\":[{\"url\":\"" + IMAGE_URL + "\"}]}", MediaType.APPLICATION_JSON));

        assertEquals(IMAGE_URL, gateway.generate("画一只猫", "m1", "512x512"));
        server.verify();
    }

    @Test
    void generateFallsBackToConfiguredModelAndSize() {
        server.expect(requestTo(BASE_URL + "/images/generations"))
                .andExpect(content().json(
                        "{\"model\":\"default-model\",\"prompt\":\"p\",\"size\":\"1024x1024\",\"n\":1}", true))
                .andRespond(withSuccess("{\"data\":[{\"url\":\"" + IMAGE_URL + "\"}]}", MediaType.APPLICATION_JSON));

        assertEquals(IMAGE_URL, gateway.generate("p", null, null));
        server.verify();
    }

    @Test
    void editSendsSingleImageAndNoPromptExtendMode() {
        server.expect(requestTo(BASE_URL + "/images/generations"))
                .andExpect(content().json(
                        "{\"model\":\"m1\",\"prompt\":\"p\",\"image\":\"https://ref.example.com/a.png\","
                                + "\"size\":\"1024x1024\",\"n\":1}", true))
                .andRespond(withSuccess("{\"data\":[{\"url\":\"" + IMAGE_URL + "\"}]}", MediaType.APPLICATION_JSON));

        assertEquals(IMAGE_URL, gateway.edit("p", "https://ref.example.com/a.png", "m1", "1024x1024"));
        server.verify();
    }

    @Test
    void providerErrorMapsToBusinessException() {
        server.expect(requestTo(BASE_URL + "/images/generations"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":\"InvalidParameter\",\"message\":\"bad prompt\"}}"));

        BusinessException error = assertThrows(BusinessException.class,
                () -> gateway.generate("p", "m1", null));
        assertEquals("图片生成失败，请稍后重试", error.getMessage());
    }

    @Test
    void rateLimitMapsToBusyBusinessException() {
        server.expect(requestTo(BASE_URL + "/images/generations"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":\"Throttling\",\"message\":\"busy\"}}"));

        BusinessException error = assertThrows(BusinessException.class,
                () -> gateway.generate("p", "m1", null));
        assertEquals("当前生成人数较多，请稍后重试", error.getMessage());
    }

    @Test
    void serverErrorMapsToUnknownPlatformException() {
        server.expect(requestTo(BASE_URL + "/images/generations"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":\"InternalError\",\"message\":\"oops\"}}"));

        assertThrows(PlatformException.class, () -> gateway.generate("p", "m1", null));
    }

    @Test
    void emptyDataMapsToUnknownPlatformException() {
        server.expect(requestTo(BASE_URL + "/images/generations"))
                .andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        PlatformException error = assertThrows(PlatformException.class,
                () -> gateway.generate("p", "m1", null));
        assertEquals("供应商未返回图片地址", error.getMessage());
    }

    @Test
    void timeoutMapsToUnknownPlatformException() {
        SimpleClientHttpRequestFactory timeoutFactory = new SimpleClientHttpRequestFactory() {
            @Override
            protected HttpURLConnection openConnection(URL url, Proxy proxy) throws IOException {
                throw new SocketTimeoutException("Read timed out");
            }
        };
        RestClient timeoutClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestFactory(timeoutFactory)
                .build();
        QwenImageGateway timeoutGateway = new QwenImageGateway(timeoutClient, "m1", "1024x1024");

        PlatformException error = assertThrows(PlatformException.class,
                () -> timeoutGateway.generate("p", null, null));
        assertEquals("图片生成超时，结果未知", error.getMessage());
    }

    @Test
    void requestIdIsLogged() {
        Logger logger = (Logger) LoggerFactory.getLogger(QwenImageGateway.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            server.expect(requestTo(BASE_URL + "/images/generations"))
                    .andRespond(withSuccess("{\"data\":[{\"url\":\"" + IMAGE_URL + "\"}]}",
                                    MediaType.APPLICATION_JSON)
                            .header("x-request-id", "req-123"));

            gateway.generate("p", "m1", null);

            assertTrue(appender.list.stream()
                    .anyMatch(event -> event.getFormattedMessage().contains("req-123")));
        } finally {
            logger.detachAppender(appender);
        }
    }
}
