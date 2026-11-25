package com.newzkl.platform.base.biz.ai.domain.video;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.PlatformFileApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuOwnershipApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogDomain;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.event.AiTaskFinishEvent;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.storage.PlatformFileMeta;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoMaterialImportCommand;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoProviderResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoRuntimeConfigDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoStoredFileDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoSubmitCommand;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskUpdateCommand;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWalletRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWatermarkProgressDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiVideoDomainTest {

    private AiTaskRepository tasks;
    private AiVideoProviderApi provider;
    private AiVideoStorageApi storage;
    private AiWalletApi walletApi;
    private AiMediaPriceDomain mediaPriceDomain;
    private AiModelConfigApi modelConfigApi;
    private PlatformFileApi platformFileApi;
    private SpuOwnershipApi spuOwnershipApi;
    private MaterialImportApi materialImportApi;
    private AiTaskCallLogDomain callLogDomain;
    private AiGenerateEventApi eventApi;
    private AiVideoDomain domain;
    private AiVideoRuntimeConfigDTO config;

    @BeforeEach
    void setUp() {
        tasks = mock(AiTaskRepository.class);
        provider = mock(AiVideoProviderApi.class);
        storage = mock(AiVideoStorageApi.class);
        walletApi = mock(AiWalletApi.class);
        mediaPriceDomain = mock(AiMediaPriceDomain.class);
        modelConfigApi = mock(AiModelConfigApi.class);
        platformFileApi = mock(PlatformFileApi.class);
        spuOwnershipApi = mock(SpuOwnershipApi.class);
        materialImportApi = mock(MaterialImportApi.class);
        callLogDomain = mock(AiTaskCallLogDomain.class);
        eventApi = mock(AiGenerateEventApi.class);
        AiVideoSettlementDomain settlement = new AiVideoSettlementDomain(tasks, walletApi);
        domain = new AiVideoDomain(tasks, settlement, provider, storage,
                modelConfigApi, mediaPriceDomain, platformFileApi,
                callLogDomain,
                walletApi,
                eventApi,
                spuOwnershipApi, materialImportApi);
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
    void createRejectsForeignSpuBeforeReserve() {
        mockPreparedCreate();
        doThrow(new BusinessException(BaseErrorCode.PARAM, "商品不存在或不属于当前账号"))
                .when(spuOwnershipApi).requireOwned(any(), any());

        AiVideoGenerateReq req = generateReq(9L);

        assertThrows(BusinessException.class, () -> domain.create(1001L, req, config));
        verify(spuOwnershipApi).requireOwned(1001L, 9L);
        verify(tasks, never()).save(any());
        verify(walletApi, never()).deduct(any(), any(), anyString(), anyString());
    }

    @Test
    void createSkipsSpuValidationWhenSpuAbsent() {
        mockPreparedCreate();
        when(provider.submitOnce(any())).thenReturn(accepted());

        assertTrue(domain.create(1001L, generateReq(null), config).getTaskNo() != null);
        verifyNoInteractions(spuOwnershipApi);
        verify(walletApi).deduct(eq(1001L), any(), anyString(), eq("图生视频"));
    }

    @Test
    void createValidatesOwnedSpuBeforeReserve() {
        mockPreparedCreate();
        when(provider.submitOnce(any())).thenReturn(accepted());

        assertTrue(domain.create(1001L, generateReq(9L), config).getTaskNo() != null);
        verify(spuOwnershipApi).requireOwned(1001L, 9L);
    }

    @Test
    void createSingleTaskAssignsBatchNoAndSubmitsImmediately() {
        mockPreparedCreate();
        when(provider.submitOnce(any())).thenReturn(accepted());

        domain.create(1001L, generateReq(null), config);

        ArgumentCaptor<AiTaskDTO> saved = ArgumentCaptor.forClass(AiTaskDTO.class);
        verify(tasks).save(saved.capture());
        assertNotNull(saved.getValue().getBatchNo());
        verify(provider).submitOnce(any());
    }

    @Test
    void createBatchRejectsWholeBatchWhenBalanceInsufficient() {
        mockPreparedCreate();
        when(walletApi.computingBalance(1001L)).thenReturn(150L);
        AiVideoBatchGenerateReq req = batchReq(generateReq(null, "idem-1"), generateReq(null, "idem-2"));

        assertThrows(BusinessException.class, () -> domain.createBatch(1001L, req, config));

        verify(tasks, never()).save(any());
        verify(walletApi, never()).deduct(any(), any(), anyString(), anyString());
        verify(provider, never()).submitOnce(any());
    }

    @Test
    void createBatchRejectsWholeBatchWhenAnyTaskInvalid() {
        mockPreparedCreate();
        when(walletApi.computingBalance(1001L)).thenReturn(1000L);
        AiVideoGenerateReq invalid = generateReq(null, "idem-2");
        invalid.setResolution("1080");

        AiVideoBatchGenerateReq req = batchReq(generateReq(null, "idem-1"), invalid);

        assertThrows(BusinessException.class, () -> domain.createBatch(1001L, req, config));
        verify(tasks, never()).save(any());
        verify(walletApi, never()).deduct(any(), any(), anyString(), anyString());
    }

    @Test
    void createBatchBindsSameBatchNoAndQueuesTasks() {
        mockPreparedCreate();
        when(walletApi.computingBalance(1001L)).thenReturn(1000L);
        AiVideoBatchGenerateReq req = batchReq(generateReq(null, "idem-1"), generateReq(null, "idem-2"));

        AiVideoBatchGenerateRes res = domain.createBatch(1001L, req, config);

        assertNotNull(res.getBatchNo());
        assertEquals(600L, res.getTotalCost());
        assertEquals(2, res.getTasks().size());
        ArgumentCaptor<AiTaskDTO> saved = ArgumentCaptor.forClass(AiTaskDTO.class);
        verify(tasks, times(2)).save(saved.capture());
        assertTrue(saved.getAllValues().stream().allMatch(task -> res.getBatchNo().equals(task.getBatchNo())));
        assertTrue(saved.getAllValues().stream().allMatch(task -> task.getHardDeadline() != null));
        assertEquals(AiEnum.TaskStatus.PENDING, res.getTasks().get(0).getStatus());
        assertEquals(AiEnum.TaskStatus.PENDING, res.getTasks().get(1).getStatus());
        verify(provider, never()).submitOnce(any());
        verify(walletApi, times(2)).deduct(eq(1001L), eq(300L), anyString(), eq("图生视频"));
    }

    @Test
    void createBatchContinuesWhenOneTaskFails() {
        mockPreparedCreate();
        when(walletApi.computingBalance(1001L)).thenReturn(1000L);
        doThrow(new BusinessException(BaseErrorCode.PARAM, "扣费失败"))
                .doNothing().when(walletApi).deduct(any(), any(), anyString(), anyString());

        AiVideoBatchGenerateRes res = domain.createBatch(1001L,
                batchReq(generateReq(null, "idem-1"), generateReq(null, "idem-2")), config);

        assertEquals(2, res.getTasks().size());
        assertEquals(AiEnum.TaskStatus.FAILED, res.getTasks().get(0).getStatus());
        assertEquals(AiEnum.TaskStatus.PENDING, res.getTasks().get(1).getStatus());
    }

    @Test
    void createBatchSumsCostsAcrossResolutions() {
        AiModelSceneDTO scene = AiModelSceneDTO.builder()
                .sceneCode(AiEnum.ModelSceneCode.VIDEO_GENERATE.name())
                .ratios(List.of("16:9"))
                .resolutions(List.of("720", "1080"))
                .inputImageSizeMaxKb(10240)
                .descriptionLimit(3000)
                .build();
        when(modelConfigApi.requireVideoScene(1L)).thenReturn(scene);
        when(modelConfigApi.modelNames(any())).thenReturn(Map.of());
        when(platformFileApi.verify("https://cdn/first.png"))
                .thenReturn(new PlatformFileMeta(1024L, "image/png"));
        when(mediaPriceDomain.requireConfigured(AiEnum.MediaPriceCode.VIDEO_720P))
                .thenReturn(new AiMediaPriceDTO(AiEnum.MediaPriceCode.VIDEO_720P, 100L, 300L));
        when(mediaPriceDomain.requireConfigured(AiEnum.MediaPriceCode.VIDEO_1080P))
                .thenReturn(new AiMediaPriceDTO(AiEnum.MediaPriceCode.VIDEO_1080P, 300L, 500L));
        when(walletApi.computingBalance(1001L)).thenReturn(800L);
        AiVideoGenerateReq highDefinition = generateReq(null, "idem-2");
        highDefinition.setResolution("1080");

        AiVideoBatchGenerateRes res = domain.createBatch(1001L,
                batchReq(generateReq(null, "idem-1"), highDefinition), config);

        assertEquals(800L, res.getTotalCost());
        verify(walletApi).deduct(eq(1001L), eq(300L), anyString(), eq("图生视频"));
        verify(walletApi).deduct(eq(1001L), eq(500L), anyString(), eq("图生视频"));
    }

    @Test
    void createBatchValidatesEverySpuBeforeCreating() {
        mockPreparedCreate();
        when(walletApi.computingBalance(1001L)).thenReturn(1000L);

        domain.createBatch(1001L, batchReq(generateReq(9L, "idem-1"), generateReq(8L, "idem-2")), config);

        verify(spuOwnershipApi).requireOwned(1001L, 9L);
        verify(spuOwnershipApi).requireOwned(1001L, 8L);
    }

    @Test
    void createQueuesTaskWhenProviderQueueFull() {
        mockPreparedCreate();
        when(provider.submitOnce(any())).thenReturn(retryable());

        AiVideoGenerateRes res = domain.create(1001L, generateReq(null), config);

        assertTrue(res.getTaskNo() != null);
        assertEquals(AiEnum.TaskStatus.PENDING, res.getStatus());
        assertEquals("当前视频生成任务较多，已加入排队，稍后自动提交，请勿重复提交", res.getMessage());
        ArgumentCaptor<AiVideoTaskUpdateCommand> updates = ArgumentCaptor.forClass(AiVideoTaskUpdateCommand.class);
        verify(tasks, times(2)).updateVideo(updates.capture());
        AiTaskDTO queued = updates.getAllValues().get(1).getTask();
        assertEquals(AiEnum.TaskStatus.PENDING, queued.getStatus());
        assertEquals(1, queued.getAttemptCount());
        assertTrue(queued.getNextActionAt().isAfter(LocalDateTime.now().plusSeconds(50)));
        assertTrue(queued.getHardDeadline().isAfter(LocalDateTime.now().plusHours(1)));
        assertTrue(queued.getHardDeadline().isBefore(LocalDateTime.now().plusHours(3)));
        verify(walletApi).deduct(eq(1001L), any(), anyString(), eq("图生视频"));
        verify(walletApi, never()).refund(any(), any(), anyString(), anyString());
    }

    @Test
    void keepsQueuedTaskWhenRetryStillQueueFull() {
        AiTaskDTO task = queuedTask("task-6");
        when(tasks.scanVideo(any())).thenReturn(List.of(task), List.of());
        when(provider.submitOnce(any())).thenReturn(retryable());

        domain.advance(config);

        assertEquals(AiEnum.TaskStatus.PENDING, task.getStatus());
        assertEquals(2, task.getAttemptCount());
        assertTrue(task.getNextActionAt().isAfter(LocalDateTime.now().plusSeconds(50)));
    }

    @Test
    void retriesQueuedTaskWhenDue() {
        AiTaskDTO task = queuedTask("task-4");
        when(tasks.scanVideo(any())).thenReturn(List.of(task), List.of());
        when(provider.submitOnce(any())).thenReturn(accepted());

        domain.advance(config);

        assertEquals(AiEnum.TaskStatus.GENERATING, task.getStatus());
        assertEquals(2, task.getAttemptCount());
        assertEquals(123L, task.getProviderTaskId());
        assertTrue(task.getHardDeadline().isAfter(LocalDateTime.now().plusHours(47)));
        verify(walletApi, never()).deduct(any(), any(), anyString(), anyString());
    }

    @Test
    void failsAndRefundsWhenQueueWaitExpires() {
        AiTaskDTO task = queuedTask("task-5");
        task.setHardDeadline(LocalDateTime.now().minusSeconds(1));
        when(tasks.scanVideo(any())).thenReturn(List.of(task), List.of());

        domain.advance(config);

        assertEquals(AiEnum.TaskStatus.FAILED, task.getStatus());
        verify(walletApi).refund(eq(1001L), eq(100L), eq("task-5"), anyString());
        verify(provider, never()).submitOnce(any());
        verify(callLogDomain).recordFinal(any(), eq(AiEnum.TaskCallLogStatus.TIMEOUT),
                anyInt(), anyLong(), eq("视频生成排队超时，算力已退回"));
    }

    @Test
    void queuesNewTaskWhenRetryTaskWaiting() {
        mockPreparedCreate();
        when(tasks.existsQueuedVideo()).thenReturn(true);

        AiVideoGenerateRes res = domain.create(1001L, generateReq(null), config);

        assertTrue(res.getTaskNo() != null);
        assertEquals(AiEnum.TaskStatus.PENDING, res.getStatus());
        assertEquals("当前视频生成任务较多，已加入排队，稍后自动提交，请勿重复提交", res.getMessage());
        verify(provider, never()).submitOnce(any());
        verify(walletApi).deduct(eq(1001L), any(), anyString(), eq("图生视频"));
        ArgumentCaptor<AiVideoTaskUpdateCommand> updates = ArgumentCaptor.forClass(AiVideoTaskUpdateCommand.class);
        verify(tasks).updateVideo(updates.capture());
        AiTaskDTO queued = updates.getValue().getTask();
        assertEquals(AiEnum.TaskStatus.PENDING, queued.getStatus());
        assertEquals(0, queued.getAttemptCount());
        assertTrue(queued.getNextActionAt().isAfter(LocalDateTime.now().plusSeconds(50)));
        assertNotNull(queued.getHardDeadline());
        assertTrue(queued.getHardDeadline().isAfter(LocalDateTime.now().plusHours(1)));
        assertTrue(queued.getHardDeadline().isBefore(LocalDateTime.now().plusHours(3)));
    }

    @Test
    void stopsSubmittingQueuedTasksAfterQueueFull() {
        AiTaskDTO first = queuedTask("task-7");
        AiTaskDTO second = queuedTask("task-8");
        when(tasks.scanVideo(any())).thenReturn(List.of(first, second), List.of());
        when(provider.submitOnce(any())).thenReturn(retryable());

        domain.advance(config);

        verify(provider, times(1)).submitOnce(any());
        assertEquals(AiEnum.TaskStatus.PENDING, first.getStatus());
        assertEquals(AiEnum.TaskStatus.PENDING, second.getStatus());
        assertTrue(first.getNextActionAt().isAfter(LocalDateTime.now().plusSeconds(50)));
        assertTrue(second.getNextActionAt().isBefore(LocalDateTime.now()));
    }

    @Test
    void keepsAdvancingGeneratingTaskAfterRetryQueueFull() {
        AiTaskDTO queued = queuedTask("task-9");
        AiTaskDTO generating = task(AiEnum.TaskStatus.GENERATING, "task-10");
        generating.setProviderTaskId(100L);
        when(tasks.scanVideo(any())).thenReturn(List.of(queued), List.of(generating), List.of());
        when(provider.submitOnce(any())).thenReturn(retryable());
        when(provider.query(100L)).thenReturn(new AiVideoProviderResultDTO());

        domain.advance(config);

        verify(provider).submitOnce(any());
        verify(provider).query(100L);
        assertEquals(AiEnum.TaskStatus.GENERATING, generating.getStatus());
    }

    @Test
    void expiresQueuedTaskOnFirstSubmitWhenDeadlinePassed() {
        AiTaskDTO task = queuedTask("task-11");
        task.setAttemptCount(0);
        task.setHardDeadline(LocalDateTime.now().minusSeconds(1));
        when(tasks.scanVideo(any())).thenReturn(List.of(task), List.of());

        domain.advance(config);

        assertEquals(AiEnum.TaskStatus.FAILED, task.getStatus());
        verify(provider, never()).submitOnce(any());
        verify(walletApi).refund(eq(1001L), eq(100L), eq("task-11"), anyString());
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
    void successImportsFirstOriginalVideoForSpu() {
        AiTaskDTO task = successTaskWithSpu();

        assertTrue(domain.advanceTask(task, config));

        ArgumentCaptor<AiVideoMaterialImportCommand> imported =
                ArgumentCaptor.forClass(AiVideoMaterialImportCommand.class);
        verify(materialImportApi).importSpuVideo(imported.capture());
        assertEquals(1001L, imported.getValue().getAccountId());
        assertEquals(9L, imported.getValue().getSpuId());
        assertEquals("task-1", imported.getValue().getTaskNo());
        assertEquals("https://videos.example.com/ai/video/task-1/0/video.mp4", imported.getValue().getUrl());
        assertEquals(15000, imported.getValue().getDurationMs());
    }

    @Test
    void importFailureDoesNotChangeSuccess() {
        AiTaskDTO task = successTaskWithSpu();
        doThrow(new IllegalStateException("素材库不可用")).when(materialImportApi).importSpuVideo(any());

        assertTrue(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.SUCCESS, task.getStatus());
        verify(materialImportApi).importSpuVideo(any());
    }

    @Test
    void successTaskIsNotImportedAgain() {
        AiTaskDTO task = successTaskWithSpu();

        assertTrue(domain.advanceTask(task, config));
        assertFalse(domain.advanceTask(task, config));

        verify(materialImportApi, times(1)).importSpuVideo(any());
    }

    @Test
    void successWithoutSpuSkipsImport() {
        AiTaskDTO task = successTaskWithSpu();
        task.setRequestParams(JSONUtil.toJsonStr(generateReq(null)));

        assertTrue(domain.advanceTask(task, config));

        verifyNoInteractions(materialImportApi);
    }

    @Test
    void publishesBatchFinishWhenAllTasksTerminal() {
        AiTaskDTO task = successTaskWithSpu();
        task.setBatchNo("batch-1");
        AiTaskDTO otherSuccess = batchTask(AiEnum.TaskStatus.SUCCESS, "task-2", "batch-1",
                LocalDateTime.now().minusMinutes(5), 9L);
        AiTaskDTO failed = batchTask(AiEnum.TaskStatus.FAILED, "task-3", "batch-1",
                LocalDateTime.now().minusMinutes(10), null);
        when(tasks.listByBatchNo(1001L, "batch-1", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of(task, otherSuccess, failed));

        assertTrue(domain.advanceTask(task, config));

        ArgumentCaptor<AiTaskFinishEvent> captor = ArgumentCaptor.forClass(AiTaskFinishEvent.class);
        verify(eventApi).publishFinish(captor.capture());
        AiTaskFinishEvent event = captor.getValue();
        assertEquals("batch-1", event.getTaskNo());
        assertEquals("batch-1", event.getBatchNo());
        assertEquals(1001L, event.getAccountId());
        assertEquals(AiEnum.ModelSceneCode.VIDEO_GENERATE.name(), event.getScene());
        assertEquals(2, event.getQuantity());
        assertEquals(9L, event.getSpuId());
        assertEquals(15, event.getDurationSeconds());
        assertEquals(task.getFinishTime(), event.getFinishTime());
    }

    @Test
    void doesNotPublishBatchFinishWhileBatchRunning() {
        AiTaskDTO task = successTaskWithSpu();
        task.setBatchNo("batch-1");
        AiTaskDTO running = batchTask(AiEnum.TaskStatus.GENERATING, "task-2", "batch-1", null, 9L);
        when(tasks.listByBatchNo(1001L, "batch-1", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of(task, running));

        assertTrue(domain.advanceTask(task, config));

        verify(eventApi, never()).publishFinish(any());
    }

    @Test
    void doesNotPublishBatchFinishWhenAllFailed() {
        AiTaskDTO task = queuedTask("task-1");
        task.setBatchNo("batch-1");
        task.setHardDeadline(LocalDateTime.now().minusSeconds(1));
        when(tasks.scanVideo(any())).thenReturn(List.of(task), List.of(), List.of());
        when(tasks.listByBatchNo(1001L, "batch-1", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of(task));

        domain.advance(config);

        assertEquals(AiEnum.TaskStatus.FAILED, task.getStatus());
        verify(eventApi, never()).publishFinish(any());
    }

    @Test
    void publishesBatchFinishWhenSupplierFailureCompletesBatch() {
        AiTaskDTO task = task(AiEnum.TaskStatus.GENERATING, "task-1");
        task.setAccountId(1001L);
        task.setBatchNo("batch-1");
        task.setProviderTaskId(100L);
        task.setScene(AiEnum.ModelSceneCode.VIDEO_GENERATE.name());
        task.setCost(100L);
        AiVideoProviderResultDTO failed = new AiVideoProviderResultDTO();
        failed.setStatus(AiEnum.VideoDrawStatus.FAILED);
        failed.setErrorCode("FAILED");
        when(provider.query(100L)).thenReturn(failed);
        AiTaskDTO success = batchTask(AiEnum.TaskStatus.SUCCESS, "task-2", "batch-1",
                LocalDateTime.now().minusMinutes(1), 9L);
        when(tasks.listByBatchNo(1001L, "batch-1", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of(task, success));

        assertTrue(domain.advanceTask(task, config));

        ArgumentCaptor<AiTaskFinishEvent> captor = ArgumentCaptor.forClass(AiTaskFinishEvent.class);
        verify(eventApi).publishFinish(captor.capture());
        AiTaskFinishEvent event = captor.getValue();
        assertEquals("batch-1", event.getTaskNo());
        assertEquals(1, event.getQuantity());
        assertEquals(9L, event.getSpuId());
    }

    @Test
    void successImportsOnlyFirstResult() {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo("task-1");
        task.setStatus(AiEnum.TaskStatus.STORING);
        task.setVideoVersion(0L);
        task.setAccountId(1001L);
        task.setRequestParams(JSONUtil.toJsonStr(generateReq(9L)));
        task.setHardDeadline(LocalDateTime.now().plusHours(5));
        task.setResultDetail(JSONUtil.toJsonStr(List.of(
                storedResult("https://videos.example.com/ai/video/task-1/0/video.mp4"),
                storedResult("https://videos.example.com/ai/video/task-1/1/video.mp4"))));

        assertTrue(domain.advanceTask(task, config));

        ArgumentCaptor<AiVideoMaterialImportCommand> imported =
                ArgumentCaptor.forClass(AiVideoMaterialImportCommand.class);
        verify(materialImportApi).importSpuVideo(imported.capture());
        assertEquals("https://videos.example.com/ai/video/task-1/0/video.mp4", imported.getValue().getUrl());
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
    void marksAcceptanceUnknownWhenSubmissionCannotBeConfirmed() {
        AiTaskDTO task = task(AiEnum.TaskStatus.SUBMITTING, "task-2");
        when(tasks.scanVideo(any())).thenReturn(List.of(), List.of(task), List.of());

        domain.advance(config);

        assertEquals(AiEnum.TaskStatus.ACCEPTANCE_UNKNOWN, task.getStatus());
    }

    @Test
    void movesExpiredGenerationToDeliveryReview() {
        AiTaskDTO task = task(AiEnum.TaskStatus.GENERATING, "task-3");
        task.setProviderTaskId(100L);
        task.setHardDeadline(LocalDateTime.now().minusSeconds(1));
        when(provider.query(100L)).thenReturn(new AiVideoProviderResultDTO());

        assertTrue(domain.advanceTask(task, config));

        assertEquals(AiEnum.TaskStatus.DELIVERY_REVIEW, task.getStatus());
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

    private void mockPreparedCreate() {
        AiModelSceneDTO scene = AiModelSceneDTO.builder()
                .sceneCode(AiEnum.ModelSceneCode.VIDEO_GENERATE.name())
                .ratios(List.of("16:9"))
                .resolutions(List.of("720"))
                .inputImageSizeMaxKb(10240)
                .descriptionLimit(3000)
                .build();
        when(modelConfigApi.requireVideoScene(1L)).thenReturn(scene);
        when(modelConfigApi.modelNames(any())).thenReturn(Map.of());
        when(platformFileApi.verify("https://cdn/first.png"))
                .thenReturn(new PlatformFileMeta(1024L, "image/png"));
        when(mediaPriceDomain.requireConfigured(AiEnum.MediaPriceCode.VIDEO_720P))
                .thenReturn(new AiMediaPriceDTO(AiEnum.MediaPriceCode.VIDEO_720P, 100L, 300L));
    }

    private static AiVideoGenerateReq generateReq(Long spuId) {
        return generateReq(spuId, "idem-1");
    }

    private static AiVideoGenerateReq generateReq(Long spuId, String idempotentKey) {
        AiVideoGenerateReq req = new AiVideoGenerateReq();
        req.setModelId(1L);
        req.setIdempotentKey(idempotentKey);
        req.setImageUrl("https://cdn/first.png");
        req.setPrompt("prompt");
        req.setRatio("16:9");
        req.setResolution("720");
        req.setSpuId(spuId);
        return req;
    }

    private static AiVideoBatchGenerateReq batchReq(AiVideoGenerateReq... items) {
        AiVideoBatchGenerateReq req = new AiVideoBatchGenerateReq();
        req.setTasks(List.of(items));
        return req;
    }

    private static AiVideoProviderResultDTO accepted() {
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        result.setAccepted(true);
        result.setRejected(false);
        result.setProviderTaskId(123L);
        return result;
    }

    private static AiVideoProviderResultDTO retryable() {
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        result.setAccepted(false);
        result.setRejected(false);
        result.setRetryable(true);
        result.setErrorCode("QUEUE_FULL");
        return result;
    }

    private static AiTaskDTO queuedTask(String taskNo) {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(taskNo);
        task.setBizType(AiEnum.TaskBizType.VIDEO);
        task.setStatus(AiEnum.TaskStatus.PENDING);
        task.setScene(AiEnum.ModelSceneCode.VIDEO_GENERATE.name());
        task.setVideoVersion(0L);
        task.setAttemptCount(1);
        task.setAccountId(1001L);
        task.setCost(100L);
        task.setHardDeadline(LocalDateTime.now().plusHours(1));
        task.setNextActionAt(LocalDateTime.now().minusSeconds(1));
        task.setVideoSubmitParams(JSONUtil.toJsonStr(new AiVideoSubmitCommand()));
        return task;
    }

    private static AiTaskDTO batchTask(AiEnum.TaskStatus status, String taskNo, String batchNo,
                                       LocalDateTime finishTime, Long spuId) {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(taskNo);
        task.setBatchNo(batchNo);
        task.setAccountId(1001L);
        task.setBizType(AiEnum.TaskBizType.VIDEO);
        task.setScene(AiEnum.ModelSceneCode.VIDEO_GENERATE.name());
        task.setStatus(status);
        task.setFinishTime(finishTime);
        task.setRequestParams(JSONUtil.toJsonStr(generateReq(spuId)));
        return task;
    }

    private AiTaskDTO successTaskWithSpu() {
        AiTaskDTO task = taskWithOriginal();
        task.setAccountId(1001L);
        task.setScene(AiEnum.ModelSceneCode.VIDEO_GENERATE.name());
        task.setRequestParams(JSONUtil.toJsonStr(generateReq(9L)));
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
        return task;
    }

    private static AiVideoResultDTO storedResult(String videoUrl) {
        AiVideoResultDTO result = new AiVideoResultDTO();
        result.setProviderVideoUrl("https://provider.example.com/video.mp4");
        result.setVideoUrl(videoUrl);
        result.setWatermarkedVideoUrl(videoUrl.replace("video.mp4", "watermarked.mp4"));
        return result;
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
