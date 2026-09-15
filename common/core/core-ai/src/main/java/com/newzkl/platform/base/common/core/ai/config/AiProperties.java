package com.newzkl.platform.base.common.core.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 配置（三个处理器独立 key 池）
 *
 * @author KC
 */
@ConfigurationProperties(prefix = "platform.ai")
public record AiProperties(
        AiProviderProperties chat,
        AiProviderProperties image,
        AiProviderProperties embedding
) {
}
