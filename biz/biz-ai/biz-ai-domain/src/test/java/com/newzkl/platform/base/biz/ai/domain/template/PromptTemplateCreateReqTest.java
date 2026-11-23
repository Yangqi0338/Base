package com.newzkl.platform.base.biz.ai.domain.template;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateVideoVO;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 提示词模板保存请求校验测试
 */
class PromptTemplateCreateReqTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validRequestPasses() {
        assertTrue(validator.validate(validRequest()).isEmpty());
    }

    @Test
    void rejectsMissingCategoryOrSubtitle() {
        PromptTemplateCreateReq missingCategory = validRequest();
        missingCategory.setCategory(null);
        assertEquals(1, validator.validate(missingCategory).size());

        PromptTemplateCreateReq missingSubtitle = validRequest();
        missingSubtitle.setSubtitle(null);
        assertEquals(1, validator.validate(missingSubtitle).size());

        PromptTemplateCreateReq blankSubtitle = validRequest();
        blankSubtitle.setSubtitle(" ");
        assertEquals(1, validator.validate(blankSubtitle).size());
    }

    @Test
    void rejectsTextOverLengthLimit() {
        PromptTemplateCreateReq tooLongName = validRequest();
        tooLongName.setName("x".repeat(16));
        assertEquals(1, validator.validate(tooLongName).size());

        PromptTemplateCreateReq tooLongSubtitle = validRequest();
        tooLongSubtitle.setSubtitle("x".repeat(51));
        assertEquals(1, validator.validate(tooLongSubtitle).size());

        PromptTemplateCreateReq tooLongContent = validRequest();
        tooLongContent.setContent("x".repeat(801));
        assertEquals(1, validator.validate(tooLongContent).size());
    }

    @Test
    void allowsContentAtLengthLimit() {
        PromptTemplateCreateReq req = validRequest();
        req.setContent("x".repeat(800));

        assertTrue(validator.validate(req).isEmpty());
    }

    @Test
    void rejectsBlankOrTooLongImageUrl() {
        PromptTemplateCreateReq blank = validRequest();
        blank.setImageUrls(List.of(" "));
        assertEquals(1, validator.validate(blank).size());

        PromptTemplateCreateReq tooLong = validRequest();
        tooLong.setImageUrls(List.of("https://cdn.example.com/" + "x".repeat(500)));
        assertEquals(1, validator.validate(tooLong).size());
    }

    @Test
    void rejectsVideoWithoutUrl() {
        PromptTemplateCreateReq req = validRequest();
        PromptTemplateVideoVO video = new PromptTemplateVideoVO();
        video.setCoverUrl("https://cdn.example.com/cover.jpg");
        req.setVideos(List.of(video));

        assertEquals(1, validator.validate(req).size());
    }

    @Test
    void rejectsTooLongVideoUrlOrCoverUrl() {
        PromptTemplateCreateReq tooLongUrl = validRequest();
        PromptTemplateVideoVO longUrlVideo = new PromptTemplateVideoVO();
        longUrlVideo.setUrl("https://cdn.example.com/" + "x".repeat(500));
        tooLongUrl.setVideos(List.of(longUrlVideo));
        assertEquals(1, validator.validate(tooLongUrl).size());

        PromptTemplateCreateReq tooLongCover = validRequest();
        PromptTemplateVideoVO longCoverVideo = new PromptTemplateVideoVO();
        longCoverVideo.setUrl("https://cdn.example.com/video.mp4");
        longCoverVideo.setCoverUrl("https://cdn.example.com/" + "x".repeat(500));
        tooLongCover.setVideos(List.of(longCoverVideo));
        assertEquals(1, validator.validate(tooLongCover).size());
    }

    @Test
    void rejectsUnknownCategoryCode() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        PromptTemplateCreateReq parsed = mapper.readValue("{\"category\":\"UNKNOWN\"}",
                PromptTemplateCreateReq.class);
        assertNull(parsed.getCategory());

        PromptTemplateCreateReq req = validRequest();
        req.setCategory(parsed.getCategory());
        assertFalse(validator.validate(req).isEmpty());
    }

    @Test
    void parsesKnownCategoryCode() throws Exception {
        PromptTemplateCreateReq parsed = new ObjectMapper()
                .readValue("{\"category\":\"PRODUCT_DEMO\"}", PromptTemplateCreateReq.class);

        assertEquals(AiEnum.PromptCategory.PRODUCT_DEMO, parsed.getCategory());
    }

    private static PromptTemplateCreateReq validRequest() {
        PromptTemplateCreateReq req = new PromptTemplateCreateReq();
        req.setTemplateCode("VIDEO_HOME");
        req.setType("VIDEO_PROMPT");
        req.setSceneCodes(List.of("VIDEO_GENERATE"));
        req.setCategory(AiEnum.PromptCategory.PRODUCT_DEMO);
        req.setName("商品展示");
        req.setSubtitle("多角度展示商品");
        req.setContent("商品置于家居环境");
        return req;
    }
}
