package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.domain.creation.AiCreationDomain;
import com.newzkl.platform.base.biz.ai.model.task.AiBatchRes;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AiCreationControllerTest {

    private final AiCreationDomain domain = mock(AiCreationDomain.class);

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new AiCreationController(domain))
            .build();

    @Test
    void batchResultRejectsBlankBatchNo() throws Exception {
        mockMvc.perform(post("/ai/creation/batch/result")
                        .contentType("application/json")
                        .content("{\"batchNo\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void batchResultForwardsToDomain() throws Exception {
        AiBatchRes result = new AiBatchRes();
        result.setBatchNo("batch-1");
        when(domain.batchResult(isNull(), eq("batch-1"))).thenReturn(result);

        mockMvc.perform(post("/ai/creation/batch/result")
                        .contentType("application/json")
                        .content("{\"batchNo\":\"batch-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchNo").value("batch-1"));
        verify(domain).batchResult(isNull(), eq("batch-1"));
    }
}
