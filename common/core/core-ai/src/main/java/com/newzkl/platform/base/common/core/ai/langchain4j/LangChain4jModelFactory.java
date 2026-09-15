package com.newzkl.platform.base.common.core.ai.langchain4j;

import com.newzkl.platform.base.common.core.ai.config.AiProviderProperties;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;

import java.time.Duration;

/**
 * LangChain4j 模型工厂（按配置创建模型实例）
 *
 * @author KC
 */
public final class LangChain4jModelFactory {

    private LangChain4jModelFactory() {
    }

    /**
     * 创建流式 chat 模型
     */
    public static OpenAiStreamingChatModel createStreamingChatModel(AiProviderProperties props) {
        return OpenAiStreamingChatModel.builder()
                .baseUrl(props.baseUrl())
                .apiKey(props.apiKey())
                .modelName(props.model())
                .timeout(Duration.ofSeconds(props.timeout() != null ? props.timeout() : 60))
                .build();
    }

    /**
     * 创建非流式 chat 模型
     */
    public static OpenAiChatModel createChatModel(AiProviderProperties props) {
        return OpenAiChatModel.builder()
                .baseUrl(props.baseUrl())
                .apiKey(props.apiKey())
                .modelName(props.model())
                .timeout(Duration.ofSeconds(props.timeout() != null ? props.timeout() : 60))
                .build();
    }
}
