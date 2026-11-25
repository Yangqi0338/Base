package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.application.image.service.AiImageDesignService;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDetailPageBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMainImageBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.task.AiBatchRes;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AiImageControllerTest {

    private final AiImageService service = mock(AiImageService.class);

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AiImageController(service, mock(AiImageDesignService.class)))
            .build();

    @Test
    void sceneBatchGenerateRejectsEmptyTasks() throws Exception {
        mockMvc.perform(post("/ai/image/scene/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sceneBatchGenerateRejectsTooManyTasks() throws Exception {
        String tasks = String.join(",", sceneTaskJson("idem-1"), sceneTaskJson("idem-2"),
                sceneTaskJson("idem-3"), sceneTaskJson("idem-4"), sceneTaskJson("idem-5"));

        mockMvc.perform(post("/ai/image/scene/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[" + tasks + "]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sceneBatchGenerateRejectsDuplicateIdempotentKeys() throws Exception {
        String tasks = String.join(",", sceneTaskJson("idem-1"), sceneTaskJson("idem-1"));

        mockMvc.perform(post("/ai/image/scene/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[" + tasks + "]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void whiteBackgroundBatchGenerateRejectsInvalidNestedTask() throws Exception {
        mockMvc.perform(post("/ai/image/white-background/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[{\"imageUrl\":\"https://cdn/a.png\","
                                + "\"prompt\":\"广告文案\",\"idempotentKey\":\"idem-1\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchResultRejectsBlankBatchNo() throws Exception {
        mockMvc.perform(post("/ai/image/batch/result")
                        .contentType("application/json")
                        .content("{\"batchNo\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sceneBatchGenerateForwardsToService() throws Exception {
        AiImageBatchGenerateRes result = new AiImageBatchGenerateRes("batch-1", 60L, List.of());
        when(service.generateSceneBatch(isNull(), any(AiImageSceneBatchGenerateReq.class))).thenReturn(result);

        mockMvc.perform(post("/ai/image/scene/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[" + sceneTaskJson("idem-1") + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchNo").value("batch-1"))
                .andExpect(jsonPath("$.data.totalCost").value(60));
        verify(service).generateSceneBatch(isNull(), any(AiImageSceneBatchGenerateReq.class));
    }

    @Test
    void whiteBackgroundBatchGenerateForwardsToService() throws Exception {
        AiImageBatchGenerateRes result = new AiImageBatchGenerateRes("batch-1", 30L, List.of());
        when(service.generateWhiteBackgroundBatch(isNull(), any(AiImageWhiteBackgroundBatchGenerateReq.class)))
                .thenReturn(result);

        mockMvc.perform(post("/ai/image/white-background/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[{\"modelId\":1,\"imageUrl\":\"https://cdn/a.png\","
                                + "\"prompt\":\"广告文案\",\"idempotentKey\":\"idem-1\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchNo").value("batch-1"));
        verify(service).generateWhiteBackgroundBatch(isNull(), any(AiImageWhiteBackgroundBatchGenerateReq.class));
    }

    @Test
    void mainImageBatchGenerateForwardsToService() throws Exception {
        AiImageBatchGenerateRes result = new AiImageBatchGenerateRes("batch-1", 150L, List.of());
        when(service.generateMainImageBatch(isNull(), any(AiImageMainImageBatchGenerateReq.class)))
                .thenReturn(result);

        mockMvc.perform(post("/ai/image/main-image/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[{\"modelId\":1,\"images\":[\"https://cdn/a.png\"],"
                                + "\"idempotentKey\":\"idem-1\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchNo").value("batch-1"));
        verify(service).generateMainImageBatch(isNull(), any(AiImageMainImageBatchGenerateReq.class));
    }

    @Test
    void detailPageBatchGenerateForwardsToService() throws Exception {
        AiImageBatchGenerateRes result = new AiImageBatchGenerateRes("batch-1", 150L, List.of());
        when(service.generateDetailPageBatch(isNull(), any(AiImageDetailPageBatchGenerateReq.class)))
                .thenReturn(result);

        mockMvc.perform(post("/ai/image/detail-page/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[{\"modelId\":1,\"imageUrl\":\"https://cdn/a.png\","
                                + "\"idempotentKey\":\"idem-1\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchNo").value("batch-1"));
        verify(service).generateDetailPageBatch(isNull(), any(AiImageDetailPageBatchGenerateReq.class));
    }

    @Test
    void batchResultForwardsToService() throws Exception {
        AiBatchRes result = new AiBatchRes();
        result.setBatchNo("batch-1");
        when(service.batchResult(isNull(), eq("batch-1"))).thenReturn(result);

        mockMvc.perform(post("/ai/image/batch/result")
                        .contentType("application/json")
                        .content("{\"batchNo\":\"batch-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchNo").value("batch-1"));
        verify(service).batchResult(isNull(), eq("batch-1"));
    }

    private static String sceneTaskJson(String idempotentKey) {
        return "{\"modelId\":1,\"imageUrls\":[\"https://cdn/a.png\"],\"len\":2,"
                + "\"idempotentKey\":\"" + idempotentKey + "\"}";
    }
}
