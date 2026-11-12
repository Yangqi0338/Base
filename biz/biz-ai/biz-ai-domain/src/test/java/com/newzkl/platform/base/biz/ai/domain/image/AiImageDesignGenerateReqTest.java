package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignGenerateReq;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 图片设计请求必填校验测试
 */
class AiImageDesignGenerateReqTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validRequestPasses() {
        assertTrue(validator.validate(validRequest()).isEmpty());
    }

    @Test
    void rejectsMissingModelId() {
        AiImageDesignGenerateReq req = validRequest();
        req.setModelId(null);

        assertEquals(1, validator.validate(req).size());
    }

    @Test
    void rejectsBlankPrompt() {
        AiImageDesignGenerateReq req = validRequest();
        req.setUserPrompt(" ");

        assertEquals(1, validator.validate(req).size());
    }

    @Test
    void rejectsMissingOrTooLongIdempotentKey() {
        AiImageDesignGenerateReq missing = validRequest();
        missing.setIdempotentKey(null);
        assertEquals(1, validator.validate(missing).size());

        AiImageDesignGenerateReq tooLong = validRequest();
        tooLong.setIdempotentKey("x".repeat(65));
        assertEquals(1, validator.validate(tooLong).size());
    }

    private static AiImageDesignGenerateReq validRequest() {
        AiImageDesignGenerateReq req = new AiImageDesignGenerateReq();
        req.setModelId(1L);
        req.setUserPrompt("设计海报");
        req.setIdempotentKey("key-1");
        return req;
    }
}
