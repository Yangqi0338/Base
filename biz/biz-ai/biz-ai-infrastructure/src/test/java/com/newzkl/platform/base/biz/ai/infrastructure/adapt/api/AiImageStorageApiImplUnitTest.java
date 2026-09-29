package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import com.qiniu.http.Response;
import com.qiniu.storage.UploadManager;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedConstruction;

import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 图片转存边界回归测试
 *
 * <p>使用本地 HTTP 提供图片，仅隔离七牛上传网络边界
 */
class AiImageStorageApiImplUnitTest {

    private static final byte[] IMAGE = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=");

    private HttpServer server;
    private String sourceUrl;
    private String accessKey;
    private String secretKey;
    private String bucket;
    private String domain;

    @BeforeEach
    void setUp() throws Exception {
        accessKey = QiniuProperties.accessKey;
        secretKey = QiniuProperties.secretKey;
        bucket = QiniuProperties.bucket;
        domain = QiniuProperties.domain;
        QiniuProperties.accessKey = "test-ak";
        QiniuProperties.secretKey = "test-sk";
        QiniuProperties.bucket = "test-bucket";
        QiniuProperties.domain = "https://images.example.com/";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/image.png", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "image/png");
            exchange.sendResponseHeaders(200, IMAGE.length);
            try (java.io.OutputStream output = exchange.getResponseBody()) {
                output.write(IMAGE);
            }
        });
        server.createContext("/empty.png", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.createContext("/chunked.png", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "image/png");
            exchange.sendResponseHeaders(200, 0);
            try (java.io.OutputStream output = exchange.getResponseBody()) {
                output.write(IMAGE);
            }
        });
        server.start();
        sourceUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
        QiniuProperties.accessKey = accessKey;
        QiniuProperties.secretKey = secretKey;
        QiniuProperties.bucket = bucket;
        QiniuProperties.domain = domain;
    }

    @Test
    void transfersOriginalBytesAsStreamWithOverwriteToken() throws Exception {
        Response response = mock(Response.class);
        when(response.isOK()).thenReturn(true);
        when(response.bodyString()).thenReturn("{\"key\":\"ai/image/task-1/0.png\"}");
        try (MockedConstruction<UploadManager> uploads = mockConstruction(UploadManager.class,
                (manager, context) -> when(manager.put(any(InputStream.class), anyString(), anyString(),
                        isNull(), eq("image/png")))
                        .thenAnswer(invocation -> {
                            InputStream stream = invocation.getArgument(0);
                            assertArrayEquals(IMAGE, stream.readAllBytes());
                            assertEquals("ai/image/task-1/0.png", invocation.getArgument(1));
                            String token = invocation.getArgument(2);
                            String policy = new String(Base64.getUrlDecoder().decode(token.split(":")[2]),
                                    StandardCharsets.UTF_8);
                            assertEquals("test-bucket:ai/image/task-1/0.png",
                                    JSONUtil.parseObj(policy).getStr("scope"));
                            return response;
                        }))) {
            List<String> urls = new AiImageStorageApiImpl().transfer("task-1", List.of(sourceUrl + "/image.png"));
            assertEquals(List.of("https://images.example.com/ai/image/task-1/0.png"), urls);
            verify(response).close();
        }
    }

    @Test
    void transfersChunkedImageWithoutContentLength() throws Exception {
        Response response = mock(Response.class);
        when(response.isOK()).thenReturn(true);
        when(response.bodyString()).thenReturn("{\"key\":\"ai/image/task-1/0.png\"}");
        try (MockedConstruction<UploadManager> uploads = mockConstruction(UploadManager.class,
                (manager, context) -> when(manager.put(any(InputStream.class), anyString(), anyString(),
                        isNull(), eq("image/png")))
                        .thenAnswer(invocation -> {
                            assertArrayEquals(IMAGE, ((InputStream) invocation.getArgument(0)).readAllBytes());
                            return response;
                        }))) {
            assertEquals(List.of("https://images.example.com/ai/image/task-1/0.png"),
                    new AiImageStorageApiImpl().transfer("task-1", List.of(sourceUrl + "/chunked.png")));
        }
    }

    @Test
    void rejectsMissingAccessDomainBeforeUploading() {
        QiniuProperties.domain = "";
        try (MockedConstruction<UploadManager> uploads = mockConstruction(UploadManager.class)) {
            BusinessException error = assertThrows(BusinessException.class,
                    () -> new AiImageStorageApiImpl().transfer("task-1", List.of(sourceUrl + "/image.png")));
            assertTrue(error.getMessage().contains("配置"));
            verifyNoInteractions(uploads.constructed().get(0));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"images.example.com", "https://images.example.com?token=secret",
            "https://images.example.com/other-bucket"})
    void rejectsMalformedAccessDomainBeforeUploading(String invalidDomain) {
        QiniuProperties.domain = invalidDomain;
        try (MockedConstruction<UploadManager> uploads = mockConstruction(UploadManager.class)) {
            assertThrows(BusinessException.class,
                    () -> new AiImageStorageApiImpl().transfer("task-1", List.of(sourceUrl + "/image.png")));
            verifyNoInteractions(uploads.constructed().get(0));
        }
    }

    @Test
    void rejectsFailedDownloadWithoutUploading() {
        try (MockedConstruction<UploadManager> uploads = mockConstruction(UploadManager.class)) {
            BusinessException error = assertThrows(BusinessException.class,
                    () -> new AiImageStorageApiImpl().transfer("task-1", List.of(sourceUrl + "/missing.png")));
            assertTrue(error.getMessage().contains("404"));
            verifyNoInteractions(uploads.constructed().get(0));
        }
    }

    @Test
    void rejectsEmptyDownloadWithoutUploading() {
        try (MockedConstruction<UploadManager> uploads = mockConstruction(UploadManager.class)) {
            assertThrows(BusinessException.class,
                    () -> new AiImageStorageApiImpl().transfer("task-1", List.of(sourceUrl + "/empty.png")));
            verifyNoInteractions(uploads.constructed().get(0));
        }
    }

    @Test
    void rejectsUnexpectedStoredKeyAndClosesUploadResponse() throws Exception {
        Response response = mock(Response.class);
        when(response.isOK()).thenReturn(true);
        when(response.bodyString()).thenReturn("{\"key\":\"unexpected.png\"}");
        try (MockedConstruction<UploadManager> uploads = mockConstruction(UploadManager.class,
                (manager, context) -> when(manager.put(any(InputStream.class), anyString(), anyString(),
                        isNull(), eq("image/png"))).thenReturn(response))) {
            assertThrows(BusinessException.class,
                    () -> new AiImageStorageApiImpl().transfer("task-1", List.of(sourceUrl + "/image.png")));
            verify(response).close();
        }
    }
}
