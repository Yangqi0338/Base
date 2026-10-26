package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import com.qiniu.storage.BucketManager;
import com.qiniu.storage.Configuration;
import com.qiniu.storage.Region;
import com.qiniu.storage.model.FileInfo;
import com.qiniu.util.Auth;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * 七牛转存实现测试
 *
 * <p>会真实联网下载并真实上传到平台七牛空间, 上传对象落在 {@code ai/image/test-*} 目录下便于清理;
 * 源图片地址可用 {@code -Dqiniu.test.source-url=xxx} 覆盖，
 * 联网测试需显式设置 {@code -Dqiniu.test.enabled=true}，不启动 Spring、不加载 Nacos</p>
 *
 * @author Reach
 */
class AiImageStorageApiImplTest {

    /**
     * 源图片地址
     * @ext 默认取一个公开可访问的 jpg, 可用启动参数覆盖
     */
    private static final String SOURCE_IMAGE_URL = System.getProperty("qiniu.test.source-url",
            "https://img.alicdn.com/imgextra/i1/O1CN01RkHaKm4SCuC8Jcpc_!!4611686018427384029-0-aigc_biz_alg.jpg");

    /**
     * 被测实现: 只读 QiniuProperties 静态配置, 无需 Spring 容器
     */
    private final AiImageStorageApi storageApi = new AiImageStorageApiImpl();

    @Test
    @EnabledIfSystemProperty(named = "qiniu.test.enabled", matches = "true")
    @DisplayName("转存成功并返回可访问地址")
    void transferUploadsAndReturnsAccessibleUrl() {
        String taskNo = "test-" + System.currentTimeMillis();

        List<String> urls = storageApi.transfer(taskNo, List.of(SOURCE_IMAGE_URL));

        assertEquals(1, urls.size());
        String url = urls.get(0);
        assertTrue(url.startsWith(QiniuProperties.domain + "/ai/image/" + taskNo + "/"),
                "地址应落在本次任务目录下: " + url);
        // 回读校验: 上传后的地址必须真能下载到内容
        byte[] content = HttpUtil.downloadBytes(url);
        assertNotNull(content);
        assertTrue(content.length > 0, "回读内容为空: " + url);
        assertArrayEquals(HttpUtil.downloadBytes(SOURCE_IMAGE_URL), content, "转存不得改变图片内容");
        System.out.println("[七牛转存] 上传成功: " + url);
    }

    @Test
    @EnabledIfSystemProperty(named = "qiniu.test.enabled", matches = "true")
    @DisplayName("同任务号重复转存覆盖同一对象")
    void transferSameTaskNoReusesSameObject() throws Exception {
        String taskNo = "test-" + System.currentTimeMillis();
        byte[] replacement = imageBytes(0x00FF00);
        AtomicReference<byte[]> source = new AtomicReference<>(imageBytes(0xFF0000));
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/image.png", exchange -> {
            byte[] bytes = source.get();
            exchange.getResponseHeaders().set("Content-Type", "image/png");
            exchange.sendResponseHeaders(200, bytes.length);
            try (java.io.OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });
        server.start();
        try {
            String sourceUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/image.png";
            String first = storageApi.transfer(taskNo, List.of(sourceUrl)).get(0);
            source.set(replacement);
            String second = storageApi.transfer(taskNo, List.of(sourceUrl)).get(0);
            assertEquals(first, second, "对象键固定, 重复转存应覆盖同一对象而非新建");
            assertArrayEquals(replacement, HttpUtil.downloadBytes(second), "同 key 应能覆盖不同内容");
        } finally {
            server.stop(0);
        }
    }

    private byte[] imageBytes(int color) throws Exception {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, color);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    @Test
    @EnabledIfSystemProperty(named = "qiniu.test.enabled", matches = "true")
    @DisplayName("诊断: 核对空间内对象与对外地址")
    void diagnoseUploadedObject() throws Exception {
        String taskNo = "test-diag-" + System.currentTimeMillis();
        String url = storageApi.transfer(taskNo, List.of(SOURCE_IMAGE_URL)).get(0);
        String key = StrUtil.removePrefix(url, QiniuProperties.domain + "/");
        System.out.println("[诊断] 七牛对象键: " + key);
        System.out.println("[诊断] 对外地址: " + url);

        // 权威核对: 空间里确实有这个对象, 说明上传本身成功
        Auth auth = Auth.create(QiniuProperties.accessKey, QiniuProperties.secretKey);
        BucketManager bucketManager = new BucketManager(auth, new Configuration(Region.region2()));
        System.out.println("[诊断] 空间绑定域名: " + String.join(", ", bucketManager.domainList(QiniuProperties.bucket)));
        FileInfo info = bucketManager.stat(QiniuProperties.bucket, key);
        System.out.println("[诊断] 空间内已存在: fsize=" + info.fsize
                + " mimeType=" + info.mimeType + " hash=" + info.hash);

        // 对象在空间里存在却访问不到, 基本可判定是访问域名问题(未绑定该空间/空间私有/CDN 未回源)
        for (int i = 1; i <= 3; i++) {
            try {
                byte[] content = HttpUtil.downloadBytes(url + "?t=" + i);
                System.out.println("[诊断] 第 " + i + " 次回读成功, size=" + content.length);
                return;
            } catch (Exception e) {
                System.out.println("[诊断] 第 " + i + " 次回读失败: " + e.getMessage());
                Thread.sleep(2000L);
            }
        }
        fail("空间内对象存在但对外地址不可访问, 请检查域名 " + QiniuProperties.domain
                + " 是否绑定空间 " + QiniuProperties.bucket);
    }

    @Test
    @DisplayName("非图片地址直接拒绝")
    void transferRejectsUnsupportedFormat() {
        assertThrows(BusinessException.class,
                () -> storageApi.transfer("test-format", List.of("https://example.com/not-image.txt")));
    }
}
