package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.common.ddd.model.properties.QiniuProperties;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWatermarkProgressDTO;
import com.qiniu.processing.OperationManager;
import com.qiniu.processing.OperationStatus;
import com.qiniu.storage.BucketManager;
import com.qiniu.storage.model.FileInfo;
import com.qiniu.util.UrlSafeBase64;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiVideoStorageApiImplTest {

    private String accessKey;
    private String secretKey;
    private String bucket;
    private String domain;

    @BeforeEach
    void setUp() {
        accessKey = QiniuProperties.accessKey;
        secretKey = QiniuProperties.secretKey;
        bucket = QiniuProperties.bucket;
        domain = QiniuProperties.domain;
        QiniuProperties.accessKey = "test-ak";
        QiniuProperties.secretKey = "test-sk";
        QiniuProperties.bucket = "test-bucket";
        QiniuProperties.domain = "https://videos.example.com";
    }

    @AfterEach
    void tearDown() {
        QiniuProperties.accessKey = accessKey;
        QiniuProperties.secretKey = secretKey;
        QiniuProperties.bucket = bucket;
        QiniuProperties.domain = domain;
    }

    @Test
    void submitsWatermarkedVideoToSeparateKeyWithNorthWestOverlay() throws Exception {
        FileInfo image = new FileInfo();
        image.fsize = 2251;
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class,
                (manager, context) -> when(manager.stat("test-bucket", "ai/watermark/17920302093193s2mmtno.png"))
                        .thenReturn(image));
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.pfop(eq("test-bucket"),
                             eq("ai/video/task-1/0/video.mp4"), any(String.class), any(com.qiniu.util.StringMap.class)))
                             .thenReturn("persistent-1"))) {
            String id = new AiVideoStorageApiImpl().submitWatermark("task-1", 0);

            assertEquals("persistent-1", id);
            ArgumentCaptor<String> fops = ArgumentCaptor.forClass(String.class);
            verify(operations.constructed().get(0)).pfop(eq("test-bucket"),
                    eq("ai/video/task-1/0/video.mp4"), fops.capture(), any(com.qiniu.util.StringMap.class));
            assertTrue(fops.getValue().contains("/wmImage/" + UrlSafeBase64.encodeToString(
                    "kodo://test-bucket/ai/watermark/17920302093193s2mmtno.png")));
            assertTrue(fops.getValue().contains("/wmGravity/NorthWest"));
            assertTrue(fops.getValue().contains("|saveas/" + UrlSafeBase64.encodeToString(
                    "test-bucket:ai/video/task-1/0/watermarked.mp4")));
        }
    }

    @Test
    void rejectsWatermarkSubmissionWithoutPersistentId() throws Exception {
        FileInfo image = new FileInfo();
        image.fsize = 2251;
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class,
                (manager, context) -> when(manager.stat("test-bucket", "ai/watermark/17920302093193s2mmtno.png"))
                        .thenReturn(image));
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.pfop(eq("test-bucket"),
                             eq("ai/video/task-1/0/video.mp4"), any(String.class), any(com.qiniu.util.StringMap.class)))
                             .thenReturn(""))) {
            assertThrows(IllegalStateException.class,
                    () -> new AiVideoStorageApiImpl().submitWatermark("task-1", 0));
        }
    }

    @Test
    void returnsOnlyConfirmedWatermarkObject() throws Exception {
        FileInfo file = new FileInfo();
        file.fsize = 2048;
        file.hash = "watermarked-hash";
        OperationStatus pending = new OperationStatus();
        pending.code = 2;
        OperationStatus complete = new OperationStatus();
        complete.code = 0;
        OperationStatus.OperationResult result = complete.new OperationResult();
        result.code = 0;
        result.key = "ai/video/task-1/0/watermarked.mp4";
        complete.items = new OperationStatus.OperationResult[]{result};
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class,
                (manager, context) -> when(manager.stat("test-bucket", "ai/video/task-1/0/watermarked.mp4"))
                        .thenReturn(file));
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.prefop("persistent-1"))
                             .thenReturn(context.getCount() == 1 ? pending : complete))) {
            AiVideoStorageApiImpl storage = new AiVideoStorageApiImpl();
            assertFalse(storage.pollWatermark("task-1", 0, "persistent-1").isComplete());
            AiVideoWatermarkProgressDTO confirmed = storage.pollWatermark("task-1", 0, "persistent-1");
            assertTrue(confirmed.isComplete());
            assertEquals("https://videos.example.com/ai/video/task-1/0/watermarked.mp4",
                    confirmed.getFile().getUrl());
        }
    }

    @Test
    void reportsFailedOperationWithoutDeliveringVideo() throws Exception {
        OperationStatus failed = new OperationStatus();
        failed.code = 3;
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class);
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.prefop("persistent-1")).thenReturn(failed))) {
            AiVideoWatermarkProgressDTO progress = new AiVideoStorageApiImpl().pollWatermark("task-1", 0, "persistent-1");
            assertTrue(progress.isFailed());
            assertFalse(progress.isComplete());
            assertNull(progress.getFile());
        }
    }

    @Test
    void treatsNotifyFailedStatusAsCompleteWhenWatermarkExists() throws Exception {
        FileInfo file = new FileInfo();
        file.fsize = 2048;
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class,
                (manager, context) -> when(manager.stat("test-bucket", "ai/video/task-1/0/watermarked.mp4"))
                        .thenReturn(file));
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.prefop("persistent-1"))
                             .thenReturn(status(4, "ai/video/task-1/0/watermarked.mp4")))) {
            AiVideoWatermarkProgressDTO progress = new AiVideoStorageApiImpl().pollWatermark("task-1", 0, "persistent-1");
            assertTrue(progress.isComplete());
            assertFalse(progress.isFailed());
        }
    }

    @Test
    void failsNotifyFailedStatusWhenWatermarkMissing() throws Exception {
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class);
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.prefop("persistent-1"))
                             .thenReturn(status(4, "ai/video/task-1/0/watermarked.mp4")))) {
            AiVideoWatermarkProgressDTO progress = new AiVideoStorageApiImpl().pollWatermark("task-1", 0, "persistent-1");
            assertTrue(progress.isFailed());
            assertFalse(progress.isComplete());
        }
    }

    @Test
    void failsSuccessfulStatusWhenWatermarkMissing() throws Exception {
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class);
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.prefop("persistent-1"))
                             .thenReturn(status(0, "ai/video/task-1/0/watermarked.mp4")))) {
            AiVideoWatermarkProgressDTO progress = new AiVideoStorageApiImpl().pollWatermark("task-1", 0, "persistent-1");
            assertTrue(progress.isFailed());
            assertFalse(progress.isComplete());
        }
    }

    @Test
    void recoversExistingWatermarkWhenSubmissionResponseWasLost() throws Exception {
        FileInfo file = new FileInfo();
        file.fsize = 2048;
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class,
                (manager, context) -> when(manager.stat("test-bucket", "ai/video/task-1/0/watermarked.mp4"))
                        .thenReturn(file));
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class)) {
            assertTrue(new AiVideoStorageApiImpl().pollWatermark("task-1", 0, null).isComplete());
            assertTrue(operations.constructed().isEmpty());
        }
    }

    @Test
    void doesNotUseAnUnverifiedExistingWatermarkFileWhenJobFailed() throws Exception {
        FileInfo file = new FileInfo();
        file.fsize = 2048;
        OperationStatus failed = new OperationStatus();
        failed.code = 3;
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class,
                (manager, context) -> when(manager.stat("test-bucket", "ai/video/task-1/0/watermarked.mp4"))
                        .thenReturn(file));
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.prefop("persistent-1")).thenReturn(failed))) {
            AiVideoWatermarkProgressDTO progress = new AiVideoStorageApiImpl().pollWatermark("task-1", 0, "persistent-1");
            assertTrue(progress.isFailed());
            assertFalse(progress.isComplete());
        }
    }

    @Test
    void rejectsUnknownProcessingState() throws Exception {
        OperationStatus unknown = new OperationStatus();
        unknown.code = 9;
        try (MockedConstruction<BucketManager> buckets = mockConstruction(BucketManager.class);
             MockedConstruction<OperationManager> operations = mockConstruction(OperationManager.class,
                     (manager, context) -> when(manager.prefop("persistent-1")).thenReturn(unknown))) {
            assertThrows(IllegalStateException.class,
                    () -> new AiVideoStorageApiImpl().pollWatermark("task-1", 0, "persistent-1"));
        }
    }

    private static OperationStatus status(int code, String key) {
        OperationStatus status = new OperationStatus();
        status.code = code;
        OperationStatus.OperationResult result = status.new OperationResult();
        result.code = 0;
        result.key = key;
        status.items = new OperationStatus.OperationResult[]{result};
        return status;
    }
}
