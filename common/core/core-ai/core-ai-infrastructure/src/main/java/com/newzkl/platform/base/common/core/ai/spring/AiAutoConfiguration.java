package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import com.newzkl.platform.base.common.core.ai.config.QdrantProperties;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.AiEmbeddingGateway;
import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

/**
 * core-ai 自动装配
 *
 * @author KC
 */
@Slf4j
@Configuration
@EnableConfigurationProperties({QdrantProperties.class, AiProperties.Image.class})
public class AiAutoConfiguration {

    // ==================== Chat（Kimi，OpenAI 兼容端点）====================

    @Bean
    @ConditionalOnMissingBean
    public AiChatGateway aiChatGateway(
            @Value("${platform.ai.chat.base-url:https://api.moonshot.cn}") String baseUrl,
            @Value("${platform.ai.chat.api-key:}") String apiKey,
            @Value("${platform.ai.chat.model:kimi-k2-0905-preview}") String model
    ) {
        log.info("AiChatGateway 装配：model={}, baseUrl={}", model, baseUrl);
        OpenAiApi api = OpenAiApi.builder().baseUrl(baseUrl).apiKey(apiKey).build();
        ChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(org.springframework.ai.openai.OpenAiChatOptions.builder()
                        .model(model)
                        // 流式末 chunk 返回 usage 元数据（计费用）
                        .streamUsage(true)
                        .build())
                .build();
        return new SpringAiChatGateway(chatModel);
    }

    // ==================== 对话记忆（内存窗口，随会话失效清理）====================

    @Bean
    @ConditionalOnMissingBean
    public AiChatMemory aiChatMemory() {
        log.info("AiChatMemory 装配：内存窗口记忆");
        return new InMemoryAiChatMemory();
    }

    // ==================== 文本 Embedding（qwen3.7-text-embedding-flash）====================

    @Bean("textEmbeddingModel")
    @ConditionalOnMissingBean(name = "textEmbeddingModel")
    public EmbeddingModel textEmbeddingModel(
            @Value("${platform.ai.embedding.base-url:https://ws-knxwhe2v1l43a0yb.cn-beijing.maas.aliyuncs.com/compatible-mode}") String baseUrl,
            @Value("${platform.ai.embedding.api-key:}") String apiKey,
            @Value("${platform.ai.embedding.model:qwen3.7-text-embedding-flash}") String model,
            @Value("${platform.ai.embedding.dimension:1024}") int dimension
    ) {
        log.info("textEmbeddingModel 装配：model={}, baseUrl={}, dimension={}", model, baseUrl, dimension);
        OpenAiApi api = OpenAiApi.builder().baseUrl(baseUrl).apiKey(apiKey).build();
        var options = org.springframework.ai.openai.OpenAiEmbeddingOptions.builder()
                .model(model)
                .dimensions(dimension)
                .build();
        OpenAiEmbeddingModel raw = new OpenAiEmbeddingModel(api, org.springframework.ai.document.MetadataMode.EMBED, options);
        return new DimensionAwareEmbeddingModel(raw, dimension);
    }

    // ==================== 图片 Embedding（qwen2.5-vl-embedding，DashScope 原生 API，支持图片 URL）====================

    @Bean("imageEmbeddingModel")
    @ConditionalOnMissingBean(name = "imageEmbeddingModel")
    public DashScopeMultimodalEmbeddingModel imageEmbeddingModel(
            @Value("${platform.ai.embedding-image.base-url:https://ws-knxwhe2v1l43a0yb.cn-beijing.maas.aliyuncs.com/api/v1}") String baseUrl,
            @Value("${platform.ai.embedding-image.api-key:}") String apiKey,
            @Value("${platform.ai.embedding-image.model:qwen2.5-vl-embedding}") String model,
            @Value("${platform.ai.embedding-image.dimension:1024}") int dimension
    ) {
        log.info("imageEmbeddingModel 装配（DashScope 原生多模态 API）：model={}, baseUrl={}, dimension={}", model, baseUrl, dimension);
        return new DashScopeMultimodalEmbeddingModel(baseUrl, apiKey, model, dimension);
    }

    // ==================== AiEmbeddingGateway（对外 SPI，文本走文本模型，图片走多模态模型）====================

    @Bean
    @ConditionalOnMissingBean
    public AiEmbeddingGateway aiEmbeddingGateway(
            @Qualifier("textEmbeddingModel") EmbeddingModel textModel,
            @Qualifier("imageEmbeddingModel") DashScopeMultimodalEmbeddingModel imageModel
    ) {
        return new SpringAiEmbeddingGateway(textModel, imageModel);
    }

    // ==================== Image（千问，OpenAI 兼容图片端点）====================

    @Bean
    @ConditionalOnMissingBean
    public AiImageGateway aiImageGateway() {
        String baseUrl = AiProperties.Image.baseUrl;
        String apiKey = AiProperties.Image.apiKey;
        String model = AiProperties.Image.model;
        String size = AiProperties.Image.size;
        int timeoutSeconds = AiProperties.Image.timeoutSeconds;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        RestClient restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + (apiKey == null ? "" : apiKey))
                .build();
        log.info("AiImageGateway 装配：model={}, baseUrl={}, timeout={}s", model, baseUrl, timeoutSeconds);
        return new QwenImageGateway(restClient, model, size);
    }

    // ==================== 向量存储（Qdrant，spu_posts→多模态模型，user_think_posts→文本模型）====================

    @Bean
    @ConditionalOnMissingBean
    public VectorStoreGateway vectorStoreGateway(
            @Qualifier("textEmbeddingModel") EmbeddingModel textModel,
            @Qualifier("imageEmbeddingModel") DashScopeMultimodalEmbeddingModel imageModel,
            QdrantProperties properties
    ) {
        Map<String, EmbeddingModel> collectionModels = Map.of(
                AiCollectionEnum.SPU_POSTS.getCode(), imageModel,
                AiCollectionEnum.USER_THINK_POSTS.getCode(), textModel
        );
        log.info("VectorStoreGateway 装配：Qdrant={}:{}, 路由: {}→imageEmbeddingModel, {}→textEmbeddingModel",
                properties.host(), properties.grpcPort(),
                AiCollectionEnum.SPU_POSTS.getCode(), AiCollectionEnum.USER_THINK_POSTS.getCode());
        return new QdrantVectorStoreGateway(properties, textModel, collectionModels, imageModel);
    }
}
