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
import com.newzkl.platform.base.biz.ai.domain.image.strategy.ImageDesignSceneStrategy;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMeta;
import com.newzkl.platform.base.biz.ai.model.model.AiModelDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 图片设计同步生图领域测试
 */
class AiImageDesignDomainTest {

    private static final Long ACCOUNT_ID = 1L;

    private static final Long MODEL_ID = 1L;

    private static final String PROMPT = "设计一张海报";

    private static final String IDEMPOTENT_KEY = "key-1";

    private AiTaskRepository taskRepository;

    private AiImageSceneStrategyFactory strategyFactory;

    private AiWalletApi walletApi;

    private AiImageProviderApi providerApi;

    private AiImageStorageApi storageApi;

    private AiImageSettlementDomain settlement;

    private AiTaskCallLogDomain callLogDomain;

    private AiModelConfigApi modelConfigApi;

    private AiMediaPriceDomain mediaPriceDomain;

    private AiImageMetaApi imageMetaApi;

    private AiGenerateEventApi eventApi;

    private AiImageGateway imageGateway;

    private AiImageDomain domain;

    @BeforeEach
    void setUp() {
        taskRepository = mock(AiTaskRepository.class);
        strategyFactory = mock(AiImageSceneStrategyFactory.class);
        walletApi = mock(AiWalletApi.class);
        providerApi = mock(AiImageProviderApi.class);
        storageApi = mock(AiImageStorageApi.class);
        settlement = mock(AiImageSettlementDomain.class);
        callLogDomain = mock(AiTaskCallLogDomain.class);
        modelConfigApi = mock(AiModelConfigApi.class);
        mediaPriceDomain = mock(AiMediaPriceDomain.class);
        imageMetaApi = mock(AiImageMetaApi.class);
        eventApi = mock(AiGenerateEventApi.class);
        imageGateway = mock(AiImageGateway.class);
        domain = new AiImageDomain(taskRepository, strategyFactory, walletApi, providerApi, storageApi,
                settlement, callLogDomain, modelConfigApi, mediaPriceDomain, imageMetaApi, eventApi,
                imageGateway);
    }

    @Test
    void drawDesign_successDeductsAndStores() {
        prepareSuccessPath();
        when(imageGateway.generate(PROMPT, "qwen-image", "1024x1024"))
                .thenReturn("https://provider.example.com/a.png");
        when(storageApi.transfer(anyString(), eq(List.of("https://provider.example.com/a.png"))))
                .thenReturn(List.of("https://cdn.example.com/a.png"));
        when(imageMetaApi.query("https://cdn.example.com/a.png", false)).thenReturn(meta());

        AiImageDesignResult result = domain.drawDesign(ACCOUNT_ID, request());

        assertEquals(AiEnum.TaskStatus.SUCCESS, result.status());
        assertEquals("https://cdn.example.com/a.png", result.imageUrl());
        assertEquals(1024, result.width());
        assertEquals(1024, result.height());
        assertEquals(30L, result.cost());
        assertEquals(100L, result.balance());
        verify(settlement).reserve(any(AiTaskDTO.class), eq(30L));
        verify(eventApi).publish(any());
        verify(taskRepository).updateGenerated(anyString(),
                eq(List.of("https://provider.example.com/a.png")), isNull());
        verify(taskRepository).updateStored(anyString(), eq(List.of("https://cdn.example.com/a.png")));
        verify(callLogDomain).recordFinal(any(), eq(AiEnum.TaskCallLogStatus.SUCCESS), eq(1),
                anyLong(), isNull());
    }

    @Test
    void drawDesign_recordsSpuIdInTaskSnapshot() {
        prepareSuccessPath();
        when(imageGateway.generate(PROMPT, "qwen-image", "1024x1024"))
                .thenReturn("https://provider.example.com/a.png");
        when(storageApi.transfer(anyString(), eq(List.of("https://provider.example.com/a.png"))))
                .thenReturn(List.of("https://cdn.example.com/a.png"));
        when(imageMetaApi.query("https://cdn.example.com/a.png", false)).thenReturn(meta());
        AiImageDrawRequest request = request();
        request.setSpuId(9001L);

        domain.drawDesign(ACCOUNT_ID, request);

        ArgumentCaptor<AiTaskDTO> captor = ArgumentCaptor.forClass(AiTaskDTO.class);
        verify(settlement).reserve(captor.capture(), eq(30L));
        assertEquals(9001L, JSONUtil.parseObj(captor.getValue().getRequestParams()).getLong("spuId"));
    }

    @Test
    void drawDesign_providerRejectedRefunds() {
        prepareSuccessPath();
        when(imageGateway.generate(anyString(), anyString(), anyString()))
                .thenThrow(new BusinessException(602, "模型调用失败"));

        AiImageDesignResult result = domain.drawDesign(ACCOUNT_ID, request());

        assertEquals(AiEnum.TaskStatus.FAILED, result.status());
        assertEquals("模型调用失败，算力已退回", result.message());
        verify(settlement).failAndRefund(any(AiTaskDTO.class), isNull(), eq("模型调用失败，算力已退回"));
        verify(settlement, never()).failWithoutRefund(any(), any(), any());
    }

    @Test
    void drawDesign_timeoutDoesNotRefund() {
        prepareSuccessPath();
        when(imageGateway.generate(anyString(), anyString(), anyString()))
                .thenThrow(new PlatformException(500, "图片生成超时，结果未知"));

        AiImageDesignResult result = domain.drawDesign(ACCOUNT_ID, request());

        assertEquals(AiEnum.TaskStatus.FAILED, result.status());
        verify(settlement).failWithoutRefund(any(AiTaskDTO.class), isNull(),
                eq("图片生成超时，结果未知，算力未退回"));
        verify(settlement, never()).failAndRefund(any(), any(), any());
    }

    @Test
    void drawDesign_storageFailureKeepsStoringAndDoesNotRefund() {
        prepareSuccessPath();
        when(imageGateway.generate(anyString(), anyString(), anyString()))
                .thenReturn("https://provider.example.com/a.png");
        when(storageApi.transfer(anyString(), any())).thenThrow(new RuntimeException("qiniu down"));

        AiImageDesignResult result = domain.drawDesign(ACCOUNT_ID, request());

        assertEquals(AiEnum.TaskStatus.STORING, result.status());
        assertEquals("图片已生成，正在转存，请稍后在创作记录查看", result.message());
        verify(taskRepository, never()).updateStored(anyString(), any());
        verify(settlement, never()).failAndRefund(any(), any(), any());
        verify(settlement, never()).failWithoutRefund(any(), any(), any());
    }

    @Test
    void drawDesign_priceMissingRejectsBeforeTask() {
        when(modelConfigApi.requireImageModel(MODEL_ID)).thenReturn(model());
        when(modelConfigApi.modelNames(List.of(MODEL_ID))).thenReturn(Map.of(MODEL_ID, "qwen-image"));
        when(modelConfigApi.requireImageScene(MODEL_ID, "IMAGE_DESIGN")).thenReturn(scene());
        when(strategyFactory.get(AiEnum.ModelSceneCode.IMAGE_DESIGN))
                .thenReturn(new ImageDesignSceneStrategy());
        when(mediaPriceDomain.requireConfigured(AiEnum.MediaPriceCode.IMAGE_DESIGN))
                .thenThrow(new PlatformException(500, "价格档位未配置: IMAGE_DESIGN"));

        assertThrows(PlatformException.class, () -> domain.drawDesign(ACCOUNT_ID, request()));

        verify(settlement, never()).reserve(any(), anyLong());
        verifyNoInteractions(imageGateway);
    }

    @Test
    void drawDesign_balanceNotEnoughRejectsBeforeTask() {
        when(modelConfigApi.requireImageModel(MODEL_ID)).thenReturn(model());
        when(modelConfigApi.modelNames(List.of(MODEL_ID))).thenReturn(Map.of(MODEL_ID, "qwen-image"));
        when(modelConfigApi.requireImageScene(MODEL_ID, "IMAGE_DESIGN")).thenReturn(scene());
        when(strategyFactory.get(AiEnum.ModelSceneCode.IMAGE_DESIGN))
                .thenReturn(new ImageDesignSceneStrategy());
        when(mediaPriceDomain.requireConfigured(AiEnum.MediaPriceCode.IMAGE_DESIGN))
                .thenReturn(new AiMediaPriceDTO(AiEnum.MediaPriceCode.IMAGE_DESIGN, 10L, 30L));
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(0L);

        assertThrows(BusinessException.class, () -> domain.drawDesign(ACCOUNT_ID, request()));

        verify(settlement, never()).reserve(any(), anyLong());
        verifyNoInteractions(imageGateway);
    }

    @Test
    void drawDesign_unsupportedProviderRejects() {
        when(modelConfigApi.requireImageModel(MODEL_ID)).thenReturn(AiModelDTO.builder()
                .id(MODEL_ID).modelCode("other-model").providerCode("other")
                .modelType(AiEnum.ModelType.IMAGE).status(AiEnum.ModelStatus.RUNNING).build());

        assertThrows(BusinessException.class, () -> domain.drawDesign(ACCOUNT_ID, request()));

        verify(settlement, never()).reserve(any(), anyLong());
        verifyNoInteractions(imageGateway);
    }

    @Test
    void drawDesign_idempotentSuccessReplaysImage() {
        AiTaskDTO exist = new AiTaskDTO();
        exist.setTaskNo("task-existing");
        exist.setStatus(AiEnum.TaskStatus.SUCCESS);
        exist.setOssUrls(List.of("https://cdn.example.com/existing.png"));
        exist.setCost(30L);
        when(taskRepository.getByIdempotentKey(any(), eq(ACCOUNT_ID), eq(IDEMPOTENT_KEY))).thenReturn(exist);
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(70L);
        when(imageMetaApi.query("https://cdn.example.com/existing.png", false)).thenReturn(meta());

        AiImageDesignResult result = domain.drawDesign(ACCOUNT_ID, request());

        assertEquals("https://cdn.example.com/existing.png", result.imageUrl());
        assertEquals(70L, result.balance());
        verify(settlement, never()).reserve(any(), anyLong());
        verifyNoInteractions(imageGateway);
    }

    @Test
    void drawDesign_idempotentInProgressRejectsDuplicate() {
        AiTaskDTO exist = new AiTaskDTO();
        exist.setTaskNo("task-existing");
        exist.setStatus(AiEnum.TaskStatus.GENERATING);
        when(taskRepository.getByIdempotentKey(any(), eq(ACCOUNT_ID), eq(IDEMPOTENT_KEY))).thenReturn(exist);
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(70L);

        AiImageDesignResult result = domain.drawDesign(ACCOUNT_ID, request());

        assertEquals("请勿重复提交", result.message());
        verify(settlement, never()).reserve(any(), anyLong());
        verifyNoInteractions(imageGateway);
    }

    private void prepareSuccessPath() {
        when(taskRepository.getByIdempotentKey(any(), eq(ACCOUNT_ID), eq(IDEMPOTENT_KEY))).thenReturn(null);
        when(modelConfigApi.requireImageModel(MODEL_ID)).thenReturn(model());
        when(modelConfigApi.requireImageScene(MODEL_ID, "IMAGE_DESIGN")).thenReturn(scene());
        when(strategyFactory.get(AiEnum.ModelSceneCode.IMAGE_DESIGN))
                .thenReturn(new ImageDesignSceneStrategy());
        when(mediaPriceDomain.requireConfigured(AiEnum.MediaPriceCode.IMAGE_DESIGN))
                .thenReturn(new AiMediaPriceDTO(AiEnum.MediaPriceCode.IMAGE_DESIGN, 10L, 30L));
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(100L);
        when(taskRepository.updateStored(anyString(), any())).thenReturn(1);
    }

    private static AiImageDrawRequest request() {
        return new AiImageDrawRequest(MODEL_ID, AiEnum.ModelSceneCode.IMAGE_DESIGN,
                List.of(), PROMPT, 1, "1:1", null, null, null, IDEMPOTENT_KEY, null);
    }

    private static AiModelDTO model() {
        return AiModelDTO.builder()
                .id(MODEL_ID).modelCode("qwen-image").providerCode("qwen")
                .modelType(AiEnum.ModelType.IMAGE).status(AiEnum.ModelStatus.RUNNING).build();
    }

    private static AiModelSceneDTO scene() {
        return AiModelSceneDTO.builder()
                .sceneCode(AiEnum.ModelSceneCode.IMAGE_DESIGN.name())
                .ratios(List.of("1:1"))
                .inputImageCount(1)
                .descriptionLimit(1000)
                .outputCountLimit(1)
                .build();
    }

    private static AiImageMeta meta() {
        AiImageMeta meta = new AiImageMeta();
        meta.setWidth(1024);
        meta.setHeight(1024);
        return meta;
    }
}
