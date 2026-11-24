package com.newzkl.platform.base.biz.ai.domain.template;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 提示词模板对外模型契约测试
 *
 * <p>模板能力只由使用场景表达, 请求与响应不再输出模板类型</p>
 */
class PromptTemplateModelContractTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void saveRequestHasNoTemplateType() throws Exception {
        assertNoTypeField(new PromptTemplateCreateReq());
    }

    @Test
    void pageQueryHasNoTemplateType() throws Exception {
        assertNoTypeField(new PromptTemplateQuery());
    }

    @Test
    void recommendQueryHasNoTemplateType() throws Exception {
        PromptTemplateRecommendQuery query = mapper.readValue(
                "{\"sceneCode\":\"SCENE\"}", PromptTemplateRecommendQuery.class);

        assertNoTypeField(query);
    }

    @Test
    void templateResponseHasNoTemplateType() throws Exception {
        assertNoTypeField(new PromptTemplateRes());
    }

    @Test
    void saveRequestRejectsUnknownSceneCode() {
        assertThrows(JsonProcessingException.class, () -> mapper.readValue(
                "{\"sceneCodes\":[\"UNKNOWN\"]}", PromptTemplateCreateReq.class));
    }

    @Test
    void pageQueryRejectsUnknownSceneCode() {
        assertThrows(JsonProcessingException.class, () -> mapper.readValue(
                "{\"sceneCode\":\"UNKNOWN\"}", PromptTemplateQuery.class));
    }

    @Test
    void recommendQueryRejectsUnknownSceneCode() {
        assertThrows(JsonProcessingException.class, () -> mapper.readValue(
                "{\"sceneCode\":\"UNKNOWN\"}", PromptTemplateRecommendQuery.class));
    }

    private void assertNoTypeField(Object model) throws Exception {
        String json = mapper.writeValueAsString(model);
        assertFalse(json.contains("\"type\""), "不应再输出模板类型字段, 实际: " + json);
    }
}
