package com.newzkl.platform.base.biz.ai.domain.creation;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.AiBatchRes;
import com.newzkl.platform.base.biz.ai.model.task.AiCreationRecordRes;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoResultDTO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiCreationDomainTest {

    private AiTaskRepository repository;
    private AiCreationDomain domain;

    @BeforeEach
    void setUp() {
        repository = mock(AiTaskRepository.class);
        AiModelConfigApi modelConfigApi = mock(AiModelConfigApi.class);
        when(modelConfigApi.modelNames(anyList())).thenReturn(Map.of());
        MaterialImportApi materials = mock(MaterialImportApi.class);
        when(materials.importedTaskNos(anyLong(), anyList())).thenReturn(List.of());
        domain = new AiCreationDomain(repository, modelConfigApi, materials);
    }

    @Test
    void exposesOriginalAndWatermarkedUrlsOnCompletedVideo() {
        AiTaskDTO task = video(AiEnum.TaskStatus.SUCCESS);
        when(repository.getByTaskNo(1L, "task-1")).thenReturn(task);

        AiCreationRecordRes record = domain.result(1L, "task-1");

        assertEquals("https://videos.example.com/original.mp4", record.getVideoUrl());
        assertEquals("https://videos.example.com/watermarked.mp4", record.getWatermarkedVideoUrl());
    }

    @Test
    void hidesBothUrlsWhileWatermarkIsProcessing() {
        AiTaskDTO task = video(AiEnum.TaskStatus.STORING);
        when(repository.getByTaskNo(1L, "task-1")).thenReturn(task);

        AiCreationRecordRes record = domain.result(1L, "task-1");

        assertNull(record.getVideoUrl());
        assertNull(record.getWatermarkedVideoUrl());
    }

    @Test
    void keepsImageRecordWithoutVideoUrls() {
        AiTaskDTO task = video(AiEnum.TaskStatus.SUCCESS);
        task.setBizType(AiEnum.TaskBizType.IMAGE);
        task.setOssUrls(List.of("https://images.example.com/image.png"));
        when(repository.getByTaskNo(1L, "task-1")).thenReturn(task);

        AiCreationRecordRes record = domain.result(1L, "task-1");

        assertEquals(List.of("https://images.example.com/image.png"), record.getImageUrls());
        assertNull(record.getVideoUrl());
        assertNull(record.getWatermarkedVideoUrl());
    }

    @Test
    void exposesDesignFailureRefundMessage() {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo("task-1");
        task.setBizType(AiEnum.TaskBizType.IMAGE);
        task.setScene(AiEnum.ModelSceneCode.IMAGE_DESIGN.name());
        task.setStatus(AiEnum.TaskStatus.FAILED);
        task.setErrorMsg("模型调用失败，算力已退回");
        when(repository.getByTaskNo(1L, "task-1")).thenReturn(task);

        AiCreationRecordRes record = domain.result(1L, "task-1");

        assertEquals("模型调用失败，算力已退回", record.getErrorMsg());
    }

    @Test
    void keepsGenericFailureMessageForOtherScenes() {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo("task-1");
        task.setBizType(AiEnum.TaskBizType.IMAGE);
        task.setScene(AiEnum.ModelSceneCode.SCENE.name());
        task.setStatus(AiEnum.TaskStatus.FAILED);
        task.setErrorMsg("模型调用失败");
        when(repository.getByTaskNo(1L, "task-1")).thenReturn(task);

        AiCreationRecordRes record = domain.result(1L, "task-1");

        assertEquals("当前服务繁忙，本次操作未产生费用，请稍后重试", record.getErrorMsg());
    }

    @Test
    void exposesRelatedSpuIdFromRequestSnapshot() {
        AiTaskDTO task = video(AiEnum.TaskStatus.SUCCESS);
        task.setRequestParams(JSONUtil.toJsonStr(Map.of("prompt", "卖点A", "spuId", 9001L)));
        when(repository.getByTaskNo(1L, "task-1")).thenReturn(task);

        AiCreationRecordRes record = domain.result(1L, "task-1");

        assertEquals(9001L, record.getSpuId());
    }

    @Test
    void leavesSpuIdEmptyWithoutRelatedSpu() {
        AiTaskDTO task = video(AiEnum.TaskStatus.SUCCESS);
        when(repository.getByTaskNo(1L, "task-1")).thenReturn(task);

        AiCreationRecordRes record = domain.result(1L, "task-1");

        assertNull(record.getSpuId());
    }

    @Test
    void batchResultAggregatesPartialSuccessAndTaskDetails() {
        AiTaskDTO success = videoTask("task-1", AiEnum.TaskStatus.SUCCESS);
        success.setCost(300L);
        success.setCreateTime(LocalDateTime.of(2026, 11, 23, 10, 0));
        success.setRequestParams(JSONUtil.toJsonStr(Map.of("prompt", "卖点A")));
        AiTaskDTO failed = videoTask("task-2", AiEnum.TaskStatus.FAILED);
        failed.setCost(500L);
        failed.setErrorMsg("供应商拒绝");
        when(repository.listByBatchNo(1L, "batch-1", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of(success, failed));

        AiBatchRes res = domain.batchResult(1L, "batch-1", AiEnum.TaskBizType.VIDEO);

        assertEquals("batch-1", res.getBatchNo());
        assertEquals(AiEnum.BatchStatus.PARTIAL_SUCCESS, res.getStatus());
        assertEquals("部分成功", res.getStatusName());
        assertEquals(2, res.getTotalCount());
        assertEquals(1, res.getSuccessCount());
        assertEquals(1, res.getFailedCount());
        assertEquals(0, res.getProcessingCount());
        assertEquals(800L, res.getTotalCost());
        assertEquals(2, res.getTasks().size());
        assertEquals("https://videos.example.com/original.mp4", res.getTasks().get(0).getVideoUrl());
        assertEquals("卖点A", res.getTasks().get(0).getPrompt());
        assertEquals(300L, res.getTasks().get(0).getCost());
        assertEquals(LocalDateTime.of(2026, 11, 23, 10, 0), res.getTasks().get(0).getCreateTime());
        assertEquals("当前服务繁忙，本次操作未产生费用，请稍后重试", res.getTasks().get(1).getErrorMsg());
        verify(repository).listByBatchNo(1L, "batch-1", AiEnum.TaskBizType.VIDEO);
    }

    @Test
    void batchResultAggregatesProcessingWhenAnyTaskUnfinished() {
        AiTaskDTO success = videoTask("task-1", AiEnum.TaskStatus.SUCCESS);
        AiTaskDTO generating = videoTask("task-2", AiEnum.TaskStatus.GENERATING);
        when(repository.listByBatchNo(1L, "batch-1", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of(success, generating));

        AiBatchRes res = domain.batchResult(1L, "batch-1", AiEnum.TaskBizType.VIDEO);

        assertEquals(AiEnum.BatchStatus.PROCESSING, res.getStatus());
        assertEquals("处理中", res.getStatusName());
        assertEquals(2, res.getTotalCount());
        assertEquals(1, res.getSuccessCount());
        assertEquals(0, res.getFailedCount());
        assertEquals(1, res.getProcessingCount());
    }

    @Test
    void batchResultAggregatesSuccessWhenAllTasksSucceeded() {
        when(repository.listByBatchNo(1L, "batch-1", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of(
                videoTask("task-1", AiEnum.TaskStatus.SUCCESS),
                videoTask("task-2", AiEnum.TaskStatus.SUCCESS)));

        AiBatchRes res = domain.batchResult(1L, "batch-1", AiEnum.TaskBizType.VIDEO);

        assertEquals(AiEnum.BatchStatus.SUCCESS, res.getStatus());
        assertEquals(2, res.getSuccessCount());
        assertEquals(0, res.getFailedCount());
        assertEquals(0, res.getProcessingCount());
    }

    @Test
    void batchResultAggregatesFailedWhenAllTasksFailed() {
        when(repository.listByBatchNo(1L, "batch-1", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of(
                videoTask("task-1", AiEnum.TaskStatus.FAILED),
                videoTask("task-2", AiEnum.TaskStatus.FAILED)));

        AiBatchRes res = domain.batchResult(1L, "batch-1", AiEnum.TaskBizType.VIDEO);

        assertEquals(AiEnum.BatchStatus.FAILED, res.getStatus());
        assertEquals(0, res.getSuccessCount());
        assertEquals(2, res.getFailedCount());
        assertEquals(0, res.getProcessingCount());
    }

    @Test
    void batchResultRejectsUnknownOrForeignBatch() {
        when(repository.listByBatchNo(1L, "missing", AiEnum.TaskBizType.VIDEO)).thenReturn(List.of());

        assertThrows(BusinessException.class,
                () -> domain.batchResult(1L, "missing", AiEnum.TaskBizType.VIDEO));
    }

    @Test
    void batchResultQueriesByRequestedBizType() {
        AiTaskDTO image = videoTask("task-1", AiEnum.TaskStatus.SUCCESS);
        image.setBizType(AiEnum.TaskBizType.IMAGE);
        image.setScene(AiEnum.ModelSceneCode.SCENE.name());
        image.setOssUrls(List.of("https://images.example.com/image.png"));
        when(repository.listByBatchNo(1L, "batch-1", AiEnum.TaskBizType.IMAGE)).thenReturn(List.of(image));

        AiBatchRes res = domain.batchResult(1L, "batch-1", AiEnum.TaskBizType.IMAGE);

        assertEquals(AiEnum.BatchStatus.SUCCESS, res.getStatus());
        assertEquals(List.of("https://images.example.com/image.png"), res.getTasks().get(0).getImageUrls());
        verify(repository).listByBatchNo(1L, "batch-1", AiEnum.TaskBizType.IMAGE);
    }

    private AiTaskDTO video(AiEnum.TaskStatus status) {
        return videoTask("task-1", status);
    }

    private static AiTaskDTO videoTask(String taskNo, AiEnum.TaskStatus status) {
        AiVideoResultDTO result = new AiVideoResultDTO();
        result.setVideoUrl("https://videos.example.com/original.mp4");
        result.setWatermarkedVideoUrl("https://videos.example.com/watermarked.mp4");
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(taskNo);
        task.setBizType(AiEnum.TaskBizType.VIDEO);
        task.setModelId(1L);
        task.setStatus(status);
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        return task;
    }
}
