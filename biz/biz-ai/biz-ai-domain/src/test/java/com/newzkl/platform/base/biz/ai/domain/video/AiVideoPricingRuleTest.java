package com.newzkl.platform.base.biz.ai.domain.video;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 视频算力价格档映射测试
 *
 * @author KC
 */
@DisplayName("视频算力价格档")
class AiVideoPricingRuleTest {

    @Test
    @DisplayName("分辨率映射: 720 / 1080 各一档")
    void code_shouldMapResolution() {
        assertEquals(AiEnum.MediaPriceCode.VIDEO_720P, AiVideoPricingRule.code("720"));
        assertEquals(AiEnum.MediaPriceCode.VIDEO_1080P, AiVideoPricingRule.code("1080"));
    }

    @Test
    @DisplayName("未传或非法分辨率: 拒绝")
    void code_shouldRejectInvalidResolution() {
        assertThrows(BusinessException.class, () -> AiVideoPricingRule.code(null));
        assertThrows(BusinessException.class, () -> AiVideoPricingRule.code("480"));
    }
}
