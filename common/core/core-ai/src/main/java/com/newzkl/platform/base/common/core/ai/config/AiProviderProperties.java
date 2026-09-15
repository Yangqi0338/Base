package com.newzkl.platform.base.common.core.ai.config;

/**
 * 单个 AI 提供商配置（chat / image / embedding 各一份）
 *
 * @param baseUrl  中转站地址（含 /v1）
 * @param apiKey   API Key
 * @param model    默认模型名
 * @param timeout  超时秒数（默认 60）
 * @author KC
 */
public record AiProviderProperties(
        String baseUrl,
        String apiKey,
        String model,
        Integer timeout
) {
}
