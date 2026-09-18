package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.gateway.AiEmbeddingGateway;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * Spring AI 实现的 AiEmbeddingGateway
 *
 * <p>文本向量走 OpenAI 兼容协议（百炼 qwen3.7-text-embedding-flash），
 * 图片向量走 DashScope 原生 API（{@link DashScopeMultimodalEmbeddingModel}）。
 *
 * <p>由 {@link AiAutoConfiguration#aiEmbeddingGateway} 手动装配，不要加 {@code @Component}。
 *
 * @author KC
 */
public class SpringAiEmbeddingGateway implements AiEmbeddingGateway {

    private final EmbeddingModel embeddingModel;
    private final DashScopeMultimodalEmbeddingModel imageEmbeddingModel;

    public SpringAiEmbeddingGateway(EmbeddingModel embeddingModel) {
        this(embeddingModel, null);
    }

    public SpringAiEmbeddingGateway(EmbeddingModel embeddingModel, DashScopeMultimodalEmbeddingModel imageEmbeddingModel) {
        this.embeddingModel = embeddingModel;
        this.imageEmbeddingModel = imageEmbeddingModel;
    }

    @Override
    public List<float[]> embed(List<String> texts, String model) {
        EmbeddingRequest request = new EmbeddingRequest(texts, null);
        EmbeddingResponse response = embeddingModel.call(request);

        List<float[]> result = new ArrayList<>();
        if (response != null && response.getResults() != null) {
            for (var r : response.getResults()) {
                result.add(r.getOutput());
            }
        }
        return result;
    }

    @Override
    public List<float[]> embedImages(List<String> imageUrls) {
        if (imageEmbeddingModel == null) {
            throw new IllegalStateException("图片 Embedding 未配置（platform.ai.embedding-image.*）");
        }
        return imageEmbeddingModel.embedImages(imageUrls);
    }
}
