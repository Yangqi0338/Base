package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.gateway.AiEmbeddingGateway;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * Spring AI 实现的 AiEmbeddingGateway（对接百炼 text-embedding-v3）
 *
 * @author KC
 */
public class SpringAiEmbeddingGateway implements AiEmbeddingGateway {

    private final EmbeddingModel embeddingModel;

    public SpringAiEmbeddingGateway(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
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
}
