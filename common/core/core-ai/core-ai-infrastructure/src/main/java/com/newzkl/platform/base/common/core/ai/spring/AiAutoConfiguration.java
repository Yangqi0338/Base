package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.config.QdrantProperties;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.gateway.AiEmbeddingGateway;
import com.newzkl.platform.base.common.core.ai.gateway.AiImageGateway;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * core-ai 装配：chat（OpenAI/中转站）+ embedding（DashScope/百炼）+ Qdrant 向量存储
 *
 * <p>当 spring-ai-openai 和 spring-ai-alibaba-starter-dashscope 同时存在时，
 * 会产出 2 个 ChatModel + 2 个 EmbeddingModel。本配置用 @Qualifier 指定：
 * - chat 走 OpenAI ChatModel（中转站）
 * - embedding 走 DashScope EmbeddingModel（百炼 text-embedding-v3）</p>
 *
 * @author KC
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(QdrantProperties.class)
public class AiAutoConfiguration {

    // ==================== Chat（OpenAI ChatModel，走中转站）====================

    /**
     * AiChatGateway：用 OpenAI ChatModel（中转站）
     * <p>Spring AI OpenAI 自动装配的 ChatModel bean 名为 "openAiChatModel"</p>
     */
    @Bean
    @ConditionalOnBean(ChatModel.class)
    @ConditionalOnMissingBean
    public AiChatGateway aiChatGateway(
            @Qualifier("openAiChatModel") ChatModel chatModel
    ) {
        log.info("AiChatGateway 装配：ChatModel = {}", chatModel.getClass().getSimpleName());
        return new SpringAiChatGateway(chatModel);
    }

    // ==================== Embedding（DashScope EmbeddingModel，走百炼）====================

    /**
     * AiEmbeddingGateway：用 DashScope EmbeddingModel（百炼 text-embedding-v3）
     * <p>Spring AI Alibaba 自动装配的 EmbeddingModel bean 名为 "dashScopeEmbeddingModel"</p>
     */
    @Bean
    @ConditionalOnBean(EmbeddingModel.class)
    @ConditionalOnMissingBean
    public AiEmbeddingGateway aiEmbeddingGateway(
            @Qualifier("dashScopeEmbeddingModel") EmbeddingModel embeddingModel
    ) {
        log.info("AiEmbeddingGateway 装配：EmbeddingModel = {}", embeddingModel.getClass().getSimpleName());
        return new SpringAiEmbeddingGateway(embeddingModel);
    }

    // ==================== Image（占位，走蜂鸟 AI）====================

    @Bean
    @ConditionalOnMissingBean
    public AiImageGateway aiImageGateway() {
        return new NoopImageGateway();
    }

    // ==================== 向量存储（Qdrant）====================

    @Bean
    @ConditionalOnBean(EmbeddingModel.class)
    @ConditionalOnMissingBean
    public VectorStoreGateway vectorStoreGateway(
            @Qualifier("dashScopeEmbeddingModel") EmbeddingModel embeddingModel,
            QdrantProperties properties
    ) {
        log.info("VectorStoreGateway 装配：Qdrant={}:{}, collections=[user_think_posts, spu_posts]",
                properties.host(), properties.grpcPort());
        return new QdrantVectorStoreGateway(properties, embeddingModel);
    }
}
