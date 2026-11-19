package com.newzkl.platform.base.biz.ai.infrastructure.showvideos;

import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 视频供应商客户端队列满识别测试
 */
class ShowvideosVideoClientTest {

    private ServerSocket serverSocket;
    private ShowvideosVideoClient client;
    private volatile int status;
    private volatile String body;

    @BeforeEach
    void setUp() throws IOException {
        serverSocket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        Thread serverThread = new Thread(this::serve, "video-client-test");
        serverThread.setDaemon(true);
        serverThread.start();
        AiProperties properties = new AiProperties();
        properties.setVideoBaseUrl("http://127.0.0.1:" + serverSocket.getLocalPort());
        client = new ShowvideosVideoClient(properties);
    }

    @AfterEach
    void tearDown() throws IOException {
        serverSocket.close();
    }

    @Test
    void throwsQueueFullWhenProviderReturns400WithCode7001() {
        status = 400;
        body = "{\"code\":\"7001\",\"message\":\"您的生成排队任务数量已达上限\",\"data\":null}";

        assertThrows(VideoQueueFullException.class, this::submit);
    }

    @Test
    void throwsQueueFullWhenQueueFullCodeIsNumeric() {
        status = 400;
        body = "{\"code\":7001,\"message\":\"您的生成排队任务数量已达上限\",\"data\":null}";

        assertThrows(VideoQueueFullException.class, this::submit);
    }

    @Test
    void keepsRemoteExceptionWhenBusinessCodeDiffers() {
        status = 400;
        body = "{\"code\":\"7002\",\"message\":\"参数错误\"}";

        assertThrows(PlatformException.class, this::submit);
    }

    @Test
    void keepsRemoteExceptionWhenStatusIsNot400() {
        status = 500;
        body = "{\"code\":\"7001\",\"message\":\"队列已满\"}";

        assertThrows(PlatformException.class, this::submit);
    }

    private void submit() {
        client.submitAd(ShowvideosVideoClient.PATH_AD_720P_SUBMIT,
                Map.of("image_url", "https://cdn.example.com/first.png"));
    }

    private void serve() {
        try (Socket socket = serverSocket.accept()) {
            socket.setSoTimeout(5000);
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            String head = "HTTP/1.1 " + status + " X\r\nContent-Type: application/json\r\nContent-Length: "
                    + bytes.length + "\r\nConnection: close\r\n\r\n";
            OutputStream out = socket.getOutputStream();
            out.write(head.getBytes(StandardCharsets.UTF_8));
            out.write(bytes);
            out.flush();
            socket.shutdownOutput();
            byte[] drain = new byte[1024];
            while (socket.getInputStream().read(drain) != -1) {
                // 排空请求体, 避免关闭时触发连接重置
            }
        } catch (IOException ignored) {
            // 测试结束关闭监听时中断 accept
        }
    }
}
