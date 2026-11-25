package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageMetaApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageProviderApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiImageStorageApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiWalletApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiTaskRepository;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogDomain;
import com.newzkl.platform.base.biz.ai.domain.image.strategy.SceneImageStrategy;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMeta;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSubmitResult;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskDTO;
import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 生图批量创建领域测试
 */
class AiImageDomainBatchTest {

    private static final Long ACCOUNT_ID = 1L;

    private static final Long MODEL_ID = 1L;

    private static final String IMAGE_URL = "https://cdn.example.com/a.png";

    private AiTaskRepository taskRepository;

    private AiImageSceneStrategyFactory strategyFactory;

    private AiWalletApi walletApi;

    private AiImageProviderApi providerApi;

    private AiImageSettlementDomain settlement;

    private AiModelConfigApi modelConfigApi;

    private AiMediaPriceDomain mediaPriceDomain;

    private AiImageMetaApi imageMetaApi;

    private AiImageDomain domain;

    @BeforeEach
    void setUp() {
        taskRepository = mock(AiTaskRepository.class);
        strategyFactory = mock(AiImageSceneStrategyFactory.class);
        walletApi = mock(AiWalletApi.class);
        providerApi = mock(AiImageProviderApi.class);
        AiImageStorageApi storageApi = mock(AiImageStorageApi.class);
        settlement = mock(AiImageSettlementDomain.class);
        AiTaskCallLogDomain callLogDomain = mock(AiTaskCallLogDomain.class);
        modelConfigApi = mock(AiModelConfigApi.class);
        mediaPriceDomain = mock(AiMediaPriceDomain.class);
        imageMetaApi = mock(AiImageMetaApi.class);
        domain = new AiImageDomain(taskRepository, strategyFactory, walletApi, providerApi, storageApi,
                settlement, callLogDomain, modelConfigApi, mediaPriceDomain, imageMetaApi,
                mock(AiGenerateEventApi.class), mock(AiImageGateway.class));

        when(strategyFactory.get(AiEnum.ModelSceneCode.SCENE)).thenReturn(new SceneImageStrategy());
        when(modelConfigApi.requireImageScene(MODEL_ID, AiEnum.ModelSceneCode.SCENE.name())).thenReturn(scene());
        when(mediaPriceDomain.requireConfigured(AiEnum.MediaPriceCode.SCENE))
                .thenReturn(new AiMediaPriceDTO(AiEnum.MediaPriceCode.SCENE, 10L, 30L));
        when(imageMetaApi.query(eq(IMAGE_URL), eq(true))).thenReturn(meta());
        when(settlement.markGenerating(any(), any(), any(), any())).thenReturn(true);
        when(providerApi.submit(any())).thenReturn(new AiImageSubmitResult(9001L, "trace-1"));
    }

    @Test
    void createBatchRejectsWholeBatchWhenTotalCostExceedsBalance() {
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(100L);

        assertThrows(BusinessException.class,
                () -> domain.createBatch(ACCOUNT_ID, List.of(request("idem-1", 1), request("idem-2", 3))));

        verify(settlement, never()).reserve(any(), anyLong());
        verify(providerApi, never()).submit(any());
    }

    @Test
    void createBatchRejectsWholeBatchWhenAnyTaskInvalid() {
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(1000L);
        AiImageDrawRequest invalid = request("idem-2", 1);
        invalid.setRatio("2:1");

        assertThrows(BusinessException.class,
                () -> domain.createBatch(ACCOUNT_ID, List.of(request("idem-1", 1), invalid)));

        verify(settlement, never()).reserve(any(), anyLong());
        verify(providerApi, never()).submit(any());
    }

    @Test
    void createBatchBindsSameBatchNoAndSubmitsEachTask() {
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(1000L);

        AiImageBatchGenerateRes res = domain.createBatch(ACCOUNT_ID,
                List.of(request("idem-1", 1), request("idem-2", 2)));

        assertNotNull(res.getBatchNo());
        assertEquals(90L, res.getTotalCost());
        assertEquals(2, res.getTasks().size());
        assertEquals(AiEnum.TaskStatus.GENERATING, res.getTasks().get(0).getStatus());
        assertEquals(AiEnum.TaskStatus.GENERATING, res.getTasks().get(1).getStatus());
        ArgumentCaptor<AiTaskDTO> saved = ArgumentCaptor.forClass(AiTaskDTO.class);
        verify(settlement, times(2)).reserve(saved.capture(), anyLong());
        Set<String> batchNos = saved.getAllValues().stream()
                .map(AiTaskDTO::getBatchNo).collect(Collectors.toSet());
        assertEquals(Set.of(res.getBatchNo()), batchNos);
        assertEquals(List.of(30L, 60L), saved.getAllValues().stream().map(AiTaskDTO::getCost).toList());
        verify(providerApi, times(2)).submit(any());
    }

    @Test
    void createBatchWithSingleTaskWritesBatchNoAndSubmits() {
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(1000L);

        AiImageBatchGenerateRes res = domain.createBatch(ACCOUNT_ID, List.of(request("idem-1", 1)));

        ArgumentCaptor<AiTaskDTO> saved = ArgumentCaptor.forClass(AiTaskDTO.class);
        verify(settlement).reserve(saved.capture(), eq(30L));
        assertNotNull(saved.getValue().getBatchNo());
        assertEquals(1, res.getTasks().size());
        assertEquals(AiEnum.TaskStatus.GENERATING, res.getTasks().get(0).getStatus());
        verify(providerApi).submit(any());
    }

    @Test
    void createBatchContinuesWhenOneTaskFails() {
        when(walletApi.computingBalance(ACCOUNT_ID)).thenReturn(1000L);
        doThrow(new BusinessException(BaseErrorCode.PARAM.getCode(), "创建失败"))
                .when(settlement).reserve(
                        argThat(task -> "idem-1".equals(task.getIdempotentKey())), anyLong());

        AiImageBatchGenerateRes res = domain.createBatch(ACCOUNT_ID,
                List.of(request("idem-1", 1), request("idem-2", 1)));

        assertEquals(AiEnum.TaskStatus.FAILED, res.getTasks().get(0).getStatus());
        assertEquals("创建失败", res.getTasks().get(0).getMessage());
        assertEquals(AiEnum.TaskStatus.GENERATING, res.getTasks().get(1).getStatus());
        verify(providerApi, times(1)).submit(any());
    }

    private static AiImageDrawRequest request(String idempotentKey, int len) {
        return new AiImageDrawRequest(MODEL_ID, AiEnum.ModelSceneCode.SCENE, List.of(IMAGE_URL),
                "卖点", len, "1:1", null, null, null, idempotentKey, null);
    }

    private static AiModelSceneDTO scene() {
        return AiModelSceneDTO.builder()
                .sceneCode(AiEnum.ModelSceneCode.SCENE.name())
                .ratios(List.of("1:1"))
                .inputImageCount(1)
                .descriptionLimit(1000)
                .outputCountMin(1)
                .outputCountLimit(5)
                .build();
    }

    private static AiImageMeta meta() {
        AiImageMeta meta = new AiImageMeta();
        meta.setWidth(1000);
        meta.setHeight(1000);
        return meta;
    }
}
