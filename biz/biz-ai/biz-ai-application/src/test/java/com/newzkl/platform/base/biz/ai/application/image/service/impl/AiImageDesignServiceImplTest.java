package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatChunk;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 图片设计用例测试
 */
class AiImageDesignServiceImplTest {

    private static final Long ACCOUNT_ID = 1L;

    private static final Long MODEL_ID = 2L;

    private AiImageDomain aiImageDomain;

    private AiChatGateway chatGateway;

    private AiModelConfigApi modelConfigApi;

    private AiImageDesignServiceImpl service;

    @BeforeEach
    void setUp() {
        aiImageDomain = mock(AiImageDomain.class);
        chatGateway = mock(AiChatGateway.class);
        modelConfigApi = mock(AiModelConfigApi.class);
        service = new AiImageDesignServiceImpl(aiImageDomain, chatGateway, modelConfigApi);
    }

    @Test
    void designStreamsReasoningThenDelegatesToDomain() {
        when(modelConfigApi.requireImageScene(MODEL_ID, "IMAGE_DESIGN"))
                .thenReturn(AiModelSceneDTO.builder().scenePrompt("场景提示词").build());
        when(chatGateway.stream(any(AiChatRequest.class)))
                .thenReturn(Flux.just(new AiChatChunk("正在设计", null), new AiChatChunk("请稍候", "STOP")));
        when(aiImageDomain.drawDesign(any(), any())).thenReturn(successResult());
        List<String> deltas = new ArrayList<>();

        AiImageDesignResult result = service.design(ACCOUNT_ID, request(), deltas::add);

        assertEquals(List.of("正在设计", "请稍候"), deltas);
        assertEquals("https://cdn.example.com/a.png", result.imageUrl());
        ArgumentCaptor<AiChatRequest> chatCaptor = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(chatGateway).stream(chatCaptor.capture());
        assertTrue(chatCaptor.getValue().messages().get(0).content().contains("场景提示词"));
        assertEquals("设计海报", chatCaptor.getValue().messages().get(1).content());
        ArgumentCaptor<AiImageDrawRequest> drawCaptor = ArgumentCaptor.forClass(AiImageDrawRequest.class);
        verify(aiImageDomain).drawDesign(any(), drawCaptor.capture());
        assertEquals(AiEnum.ModelSceneCode.IMAGE_DESIGN, drawCaptor.getValue().getScene());
        assertEquals(1, drawCaptor.getValue().getLen());
        assertEquals("key-1", drawCaptor.getValue().getIdempotentKey());
        assertEquals(9001L, drawCaptor.getValue().getSpuId());
    }

    @Test
    void designContinuesWhenReasoningFails() {
        when(modelConfigApi.requireImageScene(MODEL_ID, "IMAGE_DESIGN"))
                .thenThrow(new IllegalStateException("scene down"));
        when(aiImageDomain.drawDesign(any(), any())).thenReturn(successResult());

        AiImageDesignResult result = service.design(ACCOUNT_ID, request(), delta -> {
        });

        assertEquals("https://cdn.example.com/a.png", result.imageUrl());
        verify(aiImageDomain).drawDesign(any(), any());
    }

    @Test
    void designMethodCarriesDistributedLock() throws Exception {
        Method method = AiImageDesignServiceImpl.class.getMethod("design", Long.class,
                AiImageDesignGenerateReq.class, Consumer.class);
        DistributedLock lock = method.getAnnotation(DistributedLock.class);

        assertNotNull(lock);
        assertEquals("'ai:image:design:' + #accountId", lock.key());
        assertEquals(0, lock.waitTime());
        assertEquals(780, lock.leaseTime());
    }

    private static AiImageDesignGenerateReq request() {
        AiImageDesignGenerateReq req = new AiImageDesignGenerateReq();
        req.setModelId(MODEL_ID);
        req.setImageUrls(List.of("https://ref.example.com/a.png"));
        req.setUserPrompt("设计海报");
        req.setRatio("1:1");
        req.setIdempotentKey("key-1");
        req.setSpuId(9001L);
        return req;
    }

    private static AiImageDesignResult successResult() {
        return new AiImageDesignResult("task-1", AiEnum.TaskStatus.SUCCESS,
                "https://cdn.example.com/a.png", 1024, 1024, "设计海报", 30L, 70L, null);
    }
}
