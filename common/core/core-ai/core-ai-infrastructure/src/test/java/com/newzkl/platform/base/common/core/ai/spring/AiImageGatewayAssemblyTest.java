package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class AiImageGatewayAssemblyTest {

    @Test
    void assemblesRealGatewayWhenApiKeyIsEmpty() {
        String apiKey = AiProperties.Image.apiKey;
        try {
            AiProperties.Image.apiKey = null;
            AiImageGateway gateway = new AiAutoConfiguration().aiImageGateway();
            assertInstanceOf(QwenImageGateway.class, gateway);
        } finally {
            AiProperties.Image.apiKey = apiKey;
        }
    }

    @Test
    void imageConfigHasExpectedDefaults() {
        assertEquals("qwen-image-2.1-turbo", AiProperties.Image.model);
        assertEquals("1024x1024", AiProperties.Image.size);
        assertEquals(600, AiProperties.Image.timeoutSeconds);
    }
}
