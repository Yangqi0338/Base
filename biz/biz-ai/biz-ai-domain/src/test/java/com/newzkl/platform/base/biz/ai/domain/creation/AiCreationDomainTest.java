package com.newzkl.platform.base.biz.ai.domain.creation;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.AiCreationRecordRes;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoResultDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiCreationDomainTest {

    private AiTaskRepository repository;
    private AiCreationDomain domain;

    @BeforeEach
    void setUp() {
        repository = mock(AiTaskRepository.class);
        MaterialImportApi materials = mock(MaterialImportApi.class);
        when(materials.importedTaskNos(1L, List.of("task-1"))).thenReturn(List.of());
        domain = new AiCreationDomain(repository, mock(AiModelConfigApi.class), materials);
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

    private AiTaskDTO video(AiEnum.TaskStatus status) {
        AiVideoResultDTO result = new AiVideoResultDTO();
        result.setVideoUrl("https://videos.example.com/original.mp4");
        result.setWatermarkedVideoUrl("https://videos.example.com/watermarked.mp4");
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo("task-1");
        task.setBizType(AiEnum.TaskBizType.VIDEO);
        task.setStatus(status);
        task.setResultDetail(JSONUtil.toJsonStr(List.of(result)));
        return task;
    }
}
