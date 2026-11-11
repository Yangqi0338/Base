package com.newzkl.platform.base.biz.ai.domain.video;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiVideoQuotaRepository;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoProviderResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoRuntimeConfigDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoStoredFileDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWalletRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWatermarkProgressDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiVideoDomainTest {

    private AiTaskRepository tasks;
    private AiVideoProviderApi provider;
    private AiVideoStorageApi storage;
    private AiVideoQuotaRepository quota;
    private AiWalletApi walletApi;
    private AiMediaPriceDomain mediaPriceDomain;
    private AiVideoDomain domain;
    private AiVideoRuntimeConfigDTO config;

    @BeforeEach
    void setUp() {
        tasks = mock(AiTaskRepository.class);
        provider = mock(AiVideoProviderApi.class);
        storage = mock(AiVideoStorageApi.class);
        quota = mock(AiVideoQuotaRepository.class);
        walletApi = mock(AiWalletApi.class);
        mediaPriceDomain = mock(AiMediaPriceDomain.class);
        AiVideoSettlementDomain settlement = new AiVideoSettlementDomain(tasks, quota, walletApi);
        domain = new AiVideoDomain(tasks, settlement, provider, storage,
                mock(com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi.class),
                mediaPriceDomain,
                mock(com.newzkl.platform.base.biz.ai.domain.adapt.api.PlatformFileApi.class),
                mock(com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogDomain.class),
                walletApi,
                mock(com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi.class));
        config = new AiVideoRuntimeConfigDTO();
        when(tasks.updateVideo(any())).thenReturn(1);
    }

    @Test
    @DisplayName("钱包概览: 读取算力余额与各分辨率算力单价, 不读取营销金")
    void wallet_shouldReturnComputingBalanceAndUnitPrices() {
        when(walletApi.computingBalance(1001L)).thenReturn(5000L);
        when(mediaPriceDomain.query(AiEnum.MediaPriceCode.VIDEO_720P))
                .thenReturn(new AiMediaPriceDTO(AiEnum.MediaPriceCode.VIDEO_720P, 300L, 300L));
        when(mediaPriceDomain.query(AiEnum.MediaPriceCode.VIDEO_1080P))
                .thenReturn(new AiMediaPriceDTO(AiEnum.MediaPriceCode.VIDEO_1080P, 500L, 500L));

        AiVideoWalletRes res = domain.wallet(1001L);

        assertEquals(5000L, res.getBalance());
        assertEquals(300L, res.getUnitPrice720P());
        assertEquals(500L, res.getUnitPrice1080P());
    }

    @Test
    void keepsTaskStoringWhileWatermarkIsProcessingWithoutReuploadingOriginal() {
        AiTaskDTO task = taskWithOriginal();
        when(storage.pollWatermark("task-1", 0, null)).thenReturn(new AiVideoWatermarkProgressDTO());
        when(storage.submitWatermark("task-1", 0)).thenReturn("persistent-1");

        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.STORING, task.getStatus());
        assertNull(task.getOssUrls());
        assertEquals("persistent-1", JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class)
                .get(0).getWatermarkPersistentId());
        verify(storage, never()).transfer(any());
        verify(provider, never()).submitOnce(any());
    }

    @Test
    void finishesOnlyWhenOriginalAndWatermarkedVideosExist() {
        AiTaskDTO task = taskWithOriginal();
        AiVideoResultDTO result = JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0);
        result.setWatermarkPersistentId("persistent-1");
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        AiVideoStoredFileDTO watermark = new AiVideoStoredFileDTO();
        watermark.setKey("ai/video/task-1/0/watermarked.mp4");
        watermark.setUrl("https://videos.example.com/ai/video/task-1/0/watermarked.mp4");
        AiVideoWatermarkProgressDTO progress = new AiVideoWatermarkProgressDTO();
        progress.setComplete(true);
        progress.setFile(watermark);
        when(storage.pollWatermark("task-1", 0, "persistent-1")).thenReturn(progress);

        assertTrue(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.SUCCESS, task.getStatus());
        assertEquals(List.of("https://videos.example.com/ai/video/task-1/0/video.mp4"), task.getOssUrls());
        assertEquals("https://videos.example.com/ai/video/task-1/0/watermarked.mp4",
                JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0).getWatermarkedVideoUrl());
        verify(storage, never()).transfer(any());
    }

    @Test
    void backsOffBeforeRetryingFailedWatermark() {
        AiTaskDTO task = taskWithOriginal();
        AiVideoResultDTO result = JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0);
        result.setWatermarkPersistentId("persistent-1");
        result.setWatermarkAttempts(1);
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        AiVideoWatermarkProgressDTO failed = new AiVideoWatermarkProgressDTO();
        failed.setFailed(true);
        when(storage.pollWatermark("task-1", 0, "persistent-1")).thenReturn(failed);

        LocalDateTime before = LocalDateTime.now();
        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.STORING, task.getStatus());
        assertNull(JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0).getWatermarkPersistentId());
        assertTrue(task.getNextActionAt().isAfter(before.plusMinutes(4)));
        verify(storage, never()).submitWatermark("task-1", 0);
        verify(storage, never()).transfer(any());
        verify(provider, never()).submitOnce(any());
    }

    @Test
    void movesWatermarkToReviewAfterRetriesExhausted() {
        AiTaskDTO task = taskWithOriginal();
        AiVideoResultDTO result = JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0);
        result.setWatermarkPersistentId("persistent-1");
        result.setWatermarkAttempts(3);
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        AiVideoWatermarkProgressDTO failed = new AiVideoWatermarkProgressDTO();
        failed.setFailed(true);
        when(storage.pollWatermark("task-1", 0, "persistent-1")).thenReturn(failed);

        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.DELIVERY_REVIEW, task.getStatus());
        verify(storage, never()).submitWatermark("task-1", 0);
    }

    @Test
    void resubmitsWatermarkWhenSentinelTimedOutAndOutputMissing() {
        AiTaskDTO task = taskWithOriginal();
        AiVideoResultDTO result = JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0);
        result.setWatermarkPersistentId("SUBMITTING");
        result.setWatermarkSubmittedAt(System.currentTimeMillis() - 16 * 60 * 1000L);
        result.setWatermarkAttempts(1);
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        when(storage.pollWatermark("task-1", 0, null)).thenReturn(new AiVideoWatermarkProgressDTO());
        when(storage.submitWatermark("task-1", 0)).thenReturn("persistent-2");

        assertFalse(domain.advanceTask(task, config));

        AiVideoResultDTO saved = JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0);
        assertEquals("persistent-2", saved.getWatermarkPersistentId());
        assertEquals(2, saved.getWatermarkAttempts());
        assertEquals(AiEnum.TaskStatus.STORING, task.getStatus());
        verify(storage).submitWatermark("task-1", 0);
    }

    @Test
    void doesNotSubmitWatermarkAfterDeadline() {
        AiTaskDTO task = taskWithOriginal();
        task.setHardDeadline(LocalDateTime.now().minusSeconds(1));
        when(storage.pollWatermark("task-1", 0, null)).thenReturn(new AiVideoWatermarkProgressDTO());

        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.DELIVERY_REVIEW, task.getStatus());
        verify(storage, never()).submitWatermark("task-1", 0);
    }

    @Test
    void doesNotResubmitWhenWatermarkSubmissionWasPersistedBeforeResponseWasLost() {
        AiTaskDTO task = taskWithOriginal();
        when(storage.pollWatermark("task-1", 0, null)).thenReturn(new AiVideoWatermarkProgressDTO());
        when(storage.submitWatermark("task-1", 0)).thenReturn("persistent-1");

        assertFalse(domain.advanceTask(task, config));
        assertEquals("persistent-1", JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class)
                .get(0).getWatermarkPersistentId());
        verify(storage).submitWatermark("task-1", 0);

        AiTaskDTO reloaded = taskWithOriginal();
        AiVideoResultDTO result = JSONUtil.toList(reloaded.getResultDetail(), AiVideoResultDTO.class).get(0);
        result.setWatermarkPersistentId("SUBMITTING");
        result.setWatermarkSubmittedAt(System.currentTimeMillis());
        reloaded.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        when(storage.pollWatermark("task-1", 0, null))
                .thenReturn(new AiVideoWatermarkProgressDTO());

        assertFalse(domain.advanceTask(reloaded, config));
        verify(storage, times(1)).submitWatermark("task-1", 0);
    }

    @Test
    void movesExpiredWatermarkToDeliveryReviewWithoutRefunding() {
        AiTaskDTO task = taskWithOriginal();
        task.setHardDeadline(LocalDateTime.now().minusSeconds(1));
        AiVideoResultDTO result = JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0);
        result.setWatermarkPersistentId("persistent-1");
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        when(storage.pollWatermark("task-1", 0, "persistent-1")).thenReturn(new AiVideoWatermarkProgressDTO());

        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.DELIVERY_REVIEW, task.getStatus());
        assertNull(task.getOssUrls());
        assertEquals("persistent-1", JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class)
                .get(0).getWatermarkPersistentId());
        verify(storage, never()).transfer(any());
    }

    @Test
    void doesNotResubmitFailedWatermarkAfterDeadline() {
        AiTaskDTO task = taskWithOriginal();
        task.setHardDeadline(LocalDateTime.now().minusSeconds(1));
        AiVideoResultDTO result = JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0);
        result.setWatermarkPersistentId("persistent-1");
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        AiVideoWatermarkProgressDTO failed = new AiVideoWatermarkProgressDTO();
        failed.setFailed(true);
        when(storage.pollWatermark("task-1", 0, "persistent-1")).thenReturn(failed);

        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.DELIVERY_REVIEW, task.getStatus());
        verify(storage, never()).submitWatermark("task-1", 0);
    }

    @Test
    void releasesSlotWhenAcceptanceBecomesUnknown() {
        AiTaskDTO task = task(AiEnum.TaskStatus.SUBMITTING, "task-2");
        when(tasks.scanVideo(any())).thenReturn(List.of(task), List.of());

        domain.advance(config);

        assertEquals(AiEnum.TaskStatus.ACCEPTANCE_UNKNOWN, task.getStatus());
        verify(quota).release("task-2");
    }

    @Test
    void releasesSlotWhenGenerationExpiresToDeliveryReview() {
        AiTaskDTO task = task(AiEnum.TaskStatus.GENERATING, "task-3");
        task.setProviderTaskId(100L);
        task.setHardDeadline(LocalDateTime.now().minusSeconds(1));
        when(provider.query(100L)).thenReturn(new AiVideoProviderResultDTO());

        assertTrue(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.DELIVERY_REVIEW, task.getStatus());
        verify(quota).release("task-3");
    }

    @Test
    void keepsStoringWhenOriginalTransferFailsBeforeDeadline() {
        AiTaskDTO task = taskWithoutStoredOriginal();
        when(storage.transfer(any())).thenThrow(new IllegalStateException("转存失败"));
        LocalDateTime before = LocalDateTime.now();

        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.STORING, task.getStatus());
        assertTrue(task.getNextActionAt().isAfter(before.plusSeconds(25)));
        verify(storage).transfer(any());
    }

    @Test
    void stopsStoringWhenTransferredResultFailsToPersist() {
        AiTaskDTO task = taskWithoutStoredOriginal();
        AiVideoStoredFileDTO stored = new AiVideoStoredFileDTO();
        stored.setKey("ai/video/task-1/0/video.mp4");
        stored.setUrl("https://videos.example.com/ai/video/task-1/0/video.mp4");
        when(storage.transfer(any())).thenReturn(stored);
        when(tasks.updateVideo(any())).thenReturn(1, 0);

        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.STORING, task.getStatus());
        verify(storage).transfer(any());
        verify(tasks, times(2)).updateVideo(any());
    }

    @Test
    void refreshesProviderResultWhenResultSnapshotIsEmpty() {
        AiTaskDTO task = taskWithOriginal();
        task.setResultDetail("[]");
        AiVideoProviderResultDTO refreshed = new AiVideoProviderResultDTO();
        AiVideoResultDTO result = new AiVideoResultDTO();
        result.setProviderVideoUrl("https://provider.example.com/video.mp4");
        refreshed.setResults(List.of(result));
        when(provider.query(any())).thenReturn(refreshed);

        assertFalse(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.STORING, task.getStatus());
        assertEquals("https://provider.example.com/video.mp4",
                JSONUtil.toList(task.getResultDetail(), AiVideoResultDTO.class).get(0).getProviderVideoUrl());
        verify(storage, never()).transfer(any());
    }

    private AiTaskDTO task(AiEnum.TaskStatus status, String taskNo) {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(taskNo);
        task.setBizType(AiEnum.TaskBizType.VIDEO);
        task.setStatus(status);
        task.setVideoVersion(0L);
        task.setAttemptCount(1);
        return task;
    }

    private AiTaskDTO taskWithoutStoredOriginal() {
        AiVideoResultDTO result = new AiVideoResultDTO();
        result.setProviderVideoUrl("https://provider.example.com/video.mp4");
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo("task-1");
        task.setStatus(AiEnum.TaskStatus.STORING);
        task.setVideoVersion(0L);
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        task.setHardDeadline(LocalDateTime.now().plusHours(5));
        return task;
    }

    private AiTaskDTO taskWithOriginal() {
        AiVideoResultDTO result = new AiVideoResultDTO();
        result.setProviderVideoUrl("https://provider.example.com/video.mp4");
        result.setVideoKey("ai/video/task-1/0/video.mp4");
        result.setVideoUrl("https://videos.example.com/ai/video/task-1/0/video.mp4");
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo("task-1");
        task.setStatus(AiEnum.TaskStatus.STORING);
        task.setVideoVersion(0L);
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        task.setHardDeadline(LocalDateTime.now().plusHours(5));
        return task;
    }
}
