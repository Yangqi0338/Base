package com.newzkl.platform.base.biz.ai.domain.image;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageMetaApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogDomain;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.event.AiTaskFinishEvent;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 生图完成事件测试
 */
class AiImageDomainFinishEventTest {

    private AiTaskRepository taskRepository;

    private AiImageStorageApi storageApi;

    private AiGenerateEventApi eventApi;

    private AiImageDomain domain;

    @BeforeEach
    void setUp() {
        taskRepository = mock(AiTaskRepository.class);
        storageApi = mock(AiImageStorageApi.class);
        eventApi = mock(AiGenerateEventApi.class);
        domain = new AiImageDomain(taskRepository, mock(AiImageSceneStrategyFactory.class),
                mock(AiWalletApi.class), mock(AiImageProviderApi.class), storageApi,
                mock(AiImageSettlementDomain.class), mock(AiTaskCallLogDomain.class),
                mock(AiModelConfigApi.class), mock(AiMediaPriceDomain.class),
                mock(AiImageMetaApi.class), eventApi, mock(AiImageGateway.class));
    }

    @Test
    void publishesSpuIdAndStoredCountForMainImage() {
        AiTaskDTO task = storingTask("T1", AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 6234L,
                List.of("https://provider/a.png", "https://provider/b.png"));
        task.setBatchNo("batch-1");
        stubStoringTasks(task);
        List<String> storedUrls = List.of("https://cdn/a.png", "https://cdn/b.png");
        when(storageApi.transfer("T1", task.getProviderUrls())).thenReturn(storedUrls);
        when(taskRepository.updateStored("T1", storedUrls)).thenReturn(1);

        domain.pollUnfinished(10, 60);

        ArgumentCaptor<AiTaskFinishEvent> captor = ArgumentCaptor.forClass(AiTaskFinishEvent.class);
        verify(eventApi).publishFinish(captor.capture());
        AiTaskFinishEvent event = captor.getValue();
        assertEquals("T1", event.getTaskNo());
        assertEquals(12345612L, event.getAccountId());
        assertEquals(AiEnum.ModelSceneCode.MAIN_IMAGE_SET.name(), event.getScene());
        assertEquals(2, event.getQuantity());
        assertEquals(6234L, event.getSpuId());
        assertEquals("batch-1", event.getBatchNo());
        assertNull(event.getDurationSeconds());
    }

    @Test
    void doesNotPublishWhenStoredAlreadyHandled() {
        AiTaskDTO task = storingTask("T2", AiEnum.ModelSceneCode.DETAIL_PAGE_SET, null,
                List.of("https://provider/a.png"));
        stubStoringTasks(task);
        List<String> storedUrls = List.of("https://cdn/a.png");
        when(storageApi.transfer("T2", task.getProviderUrls())).thenReturn(storedUrls);
        when(taskRepository.updateStored("T2", storedUrls)).thenReturn(0);

        domain.pollUnfinished(10, 60);

        verify(eventApi, never()).publishFinish(any());
    }

    @Test
    void publishesNullSpuIdWhenSnapshotMissing() {
        AiTaskDTO task = storingTask("T3", AiEnum.ModelSceneCode.SCENE, null,
                List.of("https://provider/a.png"));
        task.setRequestParams(null);
        stubStoringTasks(task);
        List<String> storedUrls = List.of("https://cdn/a.png");
        when(storageApi.transfer("T3", task.getProviderUrls())).thenReturn(storedUrls);
        when(taskRepository.updateStored("T3", storedUrls)).thenReturn(1);

        domain.pollUnfinished(10, 60);

        ArgumentCaptor<AiTaskFinishEvent> captor = ArgumentCaptor.forClass(AiTaskFinishEvent.class);
        verify(eventApi).publishFinish(captor.capture());
        AiTaskFinishEvent event = captor.getValue();
        assertEquals(AiEnum.ModelSceneCode.SCENE.name(), event.getScene());
        assertEquals(1, event.getQuantity());
        assertNull(event.getSpuId());
    }

    @Test
    void publishesDetailImageWithoutSpuId() {
        AiTaskDTO task = storingTask("T4", AiEnum.ModelSceneCode.DETAIL_PAGE_SET, null,
                List.of("https://provider/a.png"));
        stubStoringTasks(task);
        List<String> storedUrls = List.of("https://cdn/a.png");
        when(storageApi.transfer("T4", task.getProviderUrls())).thenReturn(storedUrls);
        when(taskRepository.updateStored("T4", storedUrls)).thenReturn(1);

        domain.pollUnfinished(10, 60);

        ArgumentCaptor<AiTaskFinishEvent> captor = ArgumentCaptor.forClass(AiTaskFinishEvent.class);
        verify(eventApi).publishFinish(captor.capture());
        AiTaskFinishEvent event = captor.getValue();
        assertEquals(AiEnum.ModelSceneCode.DETAIL_PAGE_SET.name(), event.getScene());
        assertEquals(1, event.getQuantity());
        assertNull(event.getSpuId());
    }

    /**
     * 构造待转存任务
     *
     * @param taskNo       任务号
     * @param scene        生图场景
     * @param spuId        关联商品主键, 可空
     * @param providerUrls 供应商产出地址
     * @return 待转存任务
     */
    private static AiTaskDTO storingTask(String taskNo, AiEnum.ModelSceneCode scene, Long spuId,
                                         List<String> providerUrls) {
        AiTaskDTO task = new AiTaskDTO();
        task.setTaskNo(taskNo);
        task.setAccountId(12345612L);
        task.setScene(scene.name());
        task.setStatus(AiEnum.TaskStatus.STORING);
        task.setProviderUrls(providerUrls);
        AiImageDrawCommand command = new AiImageDrawCommand();
        command.setModelId(1L);
        command.setScene(scene);
        command.setImageUrls(List.of("https://src/a.png"));
        command.setSpuId(spuId);
        task.setRequestParams(JSONUtil.toJsonStr(command));
        return task;
    }

    /**
     * 桩定待转存任务查询
     *
     * @param task 待转存任务
     */
    private void stubStoringTasks(AiTaskDTO task) {
        when(taskRepository.listUnfinished(eq(AiEnum.TaskBizType.IMAGE),
                eq(List.of(AiEnum.TaskStatus.PENDING, AiEnum.TaskStatus.GENERATING)), anyInt()))
                .thenReturn(List.of());
        when(taskRepository.listUnfinished(eq(AiEnum.TaskBizType.IMAGE),
                eq(List.of(AiEnum.TaskStatus.STORING)), anyInt()))
                .thenReturn(List.of(task));
    }
}
