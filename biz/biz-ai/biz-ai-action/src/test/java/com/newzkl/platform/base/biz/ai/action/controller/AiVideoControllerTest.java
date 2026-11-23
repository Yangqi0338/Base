package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.application.video.service.AiVideoService;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchRes;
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

class AiVideoControllerTest {

    private final AiVideoService service = mock(AiVideoService.class);

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AiVideoController(service))
            .build();

    @Test
    void batchGenerateRejectsEmptyTasks() throws Exception {
        mockMvc.perform(post("/ai/video/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchGenerateRejectsTooManyTasks() throws Exception {
        String tasks = String.join(",", taskJson("idem-1"), taskJson("idem-2"), taskJson("idem-3"),
                taskJson("idem-4"), taskJson("idem-5"));

        mockMvc.perform(post("/ai/video/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[" + tasks + "]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchGenerateRejectsInvalidNestedTask() throws Exception {
        mockMvc.perform(post("/ai/video/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[{\"idempotentKey\":\"idem-1\",\"imageUrl\":\"https://cdn/a.png\","
                                + "\"ratio\":\"16:9\",\"resolution\":\"720\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchGenerateRejectsDuplicateIdempotentKeys() throws Exception {
        String tasks = String.join(",", taskJson("idem-1"), taskJson("idem-1"));

        mockMvc.perform(post("/ai/video/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[" + tasks + "]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchResultRejectsBlankBatchNo() throws Exception {
        mockMvc.perform(post("/ai/video/batch/result")
                        .contentType("application/json")
                        .content("{\"batchNo\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchGenerateForwardsToService() throws Exception {
        AiVideoBatchGenerateRes result = new AiVideoBatchGenerateRes("batch-1", 300L, List.of());
        when(service.generateBatch(isNull(), any(AiVideoBatchGenerateReq.class))).thenReturn(result);

        mockMvc.perform(post("/ai/video/batch/generate")
                        .contentType("application/json")
                        .content("{\"tasks\":[" + taskJson("idem-1") + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchNo").value("batch-1"))
                .andExpect(jsonPath("$.data.totalCost").value(300));
        verify(service).generateBatch(isNull(), any(AiVideoBatchGenerateReq.class));
    }

    @Test
    void batchResultForwardsToService() throws Exception {
        AiVideoBatchRes result = new AiVideoBatchRes();
        result.setBatchNo("batch-1");
        when(service.batchResult(isNull(), eq("batch-1"))).thenReturn(result);

        mockMvc.perform(post("/ai/video/batch/result")
                        .contentType("application/json")
                        .content("{\"batchNo\":\"batch-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchNo").value("batch-1"));
        verify(service).batchResult(isNull(), eq("batch-1"));
    }

    private static String taskJson(String idempotentKey) {
        return "{\"modelId\":1,\"idempotentKey\":\"" + idempotentKey + "\","
                + "\"imageUrl\":\"https://cdn/a.png\",\"prompt\":\"p\","
                + "\"ratio\":\"16:9\",\"resolution\":\"720\"}";
    }
}
