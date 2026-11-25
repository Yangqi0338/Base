package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import com.newzkl.platform.base.biz.ai.domain.creation.AiCreationDomain;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDetailPageBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDetailPageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMainImageBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMainImageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundGenerateReq;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 生图应用服务批量入口测试
 */
class AiImageServiceImplTest {

    private static final Long ACCOUNT_ID = 1L;

    private AiImageDomain domain;

    private AiImageServiceImpl service;

    @BeforeEach
    void setUp() {
        domain = mock(AiImageDomain.class);
        service = new AiImageServiceImpl(domain, mock(AiCreationDomain.class), mock(AiProperties.class));
    }

    @Test
    void generateSceneBatchMapsEveryTaskToSceneCommand() {
        AiImageSceneGenerateReq task = new AiImageSceneGenerateReq(1L, List.of("https://cdn/a.png"),
                "卖点", "1:1", 2, Boolean.TRUE, "idem-1", 9L);
        AiImageSceneBatchGenerateReq req = new AiImageSceneBatchGenerateReq();
        req.setTasks(List.of(task));
        AiImageBatchGenerateRes expected = new AiImageBatchGenerateRes("batch-1", 60L, List.of());
        when(domain.createBatch(eq(ACCOUNT_ID), anyList())).thenReturn(expected);

        AiImageBatchGenerateRes res = service.generateSceneBatch(ACCOUNT_ID, req);

        assertSame(expected, res);
        AiImageDrawRequest draw = capturedDrawRequests().get(0);
        assertEquals(AiEnum.ModelSceneCode.SCENE, draw.getScene());
        assertEquals("卖点", draw.getUserPrompt());
        assertEquals(2, draw.getLen());
        assertEquals("idem-1", draw.getIdempotentKey());
    }

    @Test
    void generateWhiteBackgroundBatchMapsEveryTaskToWhiteBackgroundCommand() {
        AiImageWhiteBackgroundGenerateReq task = new AiImageWhiteBackgroundGenerateReq(1L,
                "https://cdn/a.png", "广告文案", "1:1", "idem-1", null);
        AiImageWhiteBackgroundBatchGenerateReq req = new AiImageWhiteBackgroundBatchGenerateReq();
        req.setTasks(List.of(task));
        when(domain.createBatch(eq(ACCOUNT_ID), anyList()))
                .thenReturn(new AiImageBatchGenerateRes("batch-1", 30L, List.of()));

        service.generateWhiteBackgroundBatch(ACCOUNT_ID, req);

        AiImageDrawRequest draw = capturedDrawRequests().get(0);
        assertEquals(AiEnum.ModelSceneCode.WHITE_BG, draw.getScene());
        assertEquals(List.of("https://cdn/a.png"), draw.getImageUrls());
        AiImageBackgroundSpec background = draw.getBackground();
        assertEquals("广告文案", background.getPrompt());
    }

    @Test
    void generateMainImageBatchMapsEveryTaskToMainImageCommand() {
        AiImageMainImageGenerateReq task = new AiImageMainImageGenerateReq(1L,
                List.of("https://cdn/a.png"), "1:1", "补充要求", "idem-1", null);
        AiImageMainImageBatchGenerateReq req = new AiImageMainImageBatchGenerateReq();
        req.setTasks(List.of(task));
        when(domain.createBatch(eq(ACCOUNT_ID), anyList()))
                .thenReturn(new AiImageBatchGenerateRes("batch-1", 150L, List.of()));

        service.generateMainImageBatch(ACCOUNT_ID, req);

        AiImageDrawRequest draw = capturedDrawRequests().get(0);
        assertEquals(AiEnum.ModelSceneCode.MAIN_IMAGE_SET, draw.getScene());
        assertEquals("补充要求", draw.getUserInput());
        assertEquals(5, draw.getLen());
    }

    @Test
    void generateDetailPageBatchMapsEveryTaskToDetailPageCommand() {
        AiImageDetailPageGenerateReq task = new AiImageDetailPageGenerateReq(1L,
                "https://cdn/a.png", "内容要求", "idem-1", null);
        AiImageDetailPageBatchGenerateReq req = new AiImageDetailPageBatchGenerateReq();
        req.setTasks(List.of(task));
        when(domain.createBatch(eq(ACCOUNT_ID), anyList()))
                .thenReturn(new AiImageBatchGenerateRes("batch-1", 150L, List.of()));

        service.generateDetailPageBatch(ACCOUNT_ID, req);

        AiImageDrawRequest draw = capturedDrawRequests().get(0);
        assertEquals(AiEnum.ModelSceneCode.DETAIL_PAGE_SET, draw.getScene());
        assertEquals("内容要求", draw.getUserPrompt());
        assertEquals(5, draw.getLen());
    }

    @SuppressWarnings("unchecked")
    private List<AiImageDrawRequest> capturedDrawRequests() {
        ArgumentCaptor<List<AiImageDrawRequest>> captor = ArgumentCaptor.forClass(List.class);
        verify(domain).createBatch(eq(ACCOUNT_ID), captor.capture());
        return captor.getValue();
    }
}
