package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.model.video.AiVideoStoredFileDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTransferCommand;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWatermarkProgressDTO;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 水印视频真实链路集成测试
 *
 * <p>走真实七牛: 转存源视频 → 提交水印处理 → 轮询到产物完成, 使用当前 {@code QiniuProperties} 配置
 * <p>源视频需为可匿名访问的 MP4 直链且响应带 Content-Length, 运行方式:
 * {@code mvn -pl biz/biz-ai/biz-ai-infrastructure -Dtest=AiVideoStorageWatermarkIT "-Dtest.video.url=https://.../video.mp4" test}
 */
class AiVideoStorageWatermarkIT {

    /**
     * 默认轮询超时秒数
     */
    private static final long DEFAULT_TIMEOUT_SECONDS = 600L;

    /**
     * 轮询间隔毫秒数
     */
    private static final long POLL_INTERVAL_MILLIS = 10_000L;

    @Test
    void generatesWatermarkedVideoFromSourceLink() throws InterruptedException {
        String sourceUrl = videoUrl();
        assumeTrue(sourceUrl != null, "未提供 -Dtest.video.url 或环境变量 TEST_VIDEO_URL, 跳过真实水印链路测试");
        long timeoutSeconds = Long.getLong("test.watermark.timeout.seconds", DEFAULT_TIMEOUT_SECONDS);

        AiVideoStorageApiImpl storage = new AiVideoStorageApiImpl();
        String taskNo = "it" + System.currentTimeMillis();

        AiVideoTransferCommand transfer = new AiVideoTransferCommand();
        transfer.setTaskNo(taskNo);
        transfer.setIndex(0);
        transfer.setSourceUrl(sourceUrl);
        AiVideoStoredFileDTO original = storage.transfer(transfer);
        assertNotNull(original.getKey());
        assertNotNull(original.getUrl());
        assertTrue(original.getSizeBytes() > 0);
        System.out.println("源视频已转存: " + original.getUrl());

        String persistentId = storage.submitWatermark(taskNo, 0);
        assertNotNull(persistentId);
        assertFalse(persistentId.isBlank());
        System.out.println("水印处理任务号: " + persistentId);

        Instant deadline = Instant.now().plusSeconds(timeoutSeconds);
        AiVideoWatermarkProgressDTO progress = storage.pollWatermark(taskNo, 0, persistentId);
        while (!progress.isComplete() && !progress.isFailed() && Instant.now().isBefore(deadline)) {
            Thread.sleep(POLL_INTERVAL_MILLIS);
            progress = storage.pollWatermark(taskNo, 0, persistentId);
        }

        assertFalse(progress.isFailed(), "水印处理失败");
        assertTrue(progress.isComplete(), "水印处理在 " + timeoutSeconds + " 秒内未完成");
        assertNotNull(progress.getFile());
        assertNotNull(progress.getFile().getUrl());
        assertTrue(progress.getFile().getSizeBytes() > 0);
        System.out.println("带水印视频: " + progress.getFile().getUrl());
    }

    /**
     * 取待测视频直链
     *
     * @return 系统属性或环境变量中的视频地址, 未提供返回 null
     */
    private static String videoUrl() {
        return "https://zztp.zzxyg88.com/ai/video/861477602161285/0/video.mp4";
    }
}
