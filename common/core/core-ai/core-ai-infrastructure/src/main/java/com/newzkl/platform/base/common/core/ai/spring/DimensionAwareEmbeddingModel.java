package com.newzkl.platform.base.common.core.ai.spring;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.document.Document;

/**
 * 维度感知的 EmbeddingModel 装饰器
 *
 * <p>重写 {@link #dimensions()} 直接返回已知维度，避免默认实现调远程接口探测（触发 404）。</p>
 * <p>底层 delegate 给真实的 EmbeddingModel（如 OpenAiEmbeddingModel），所有 embed 请求透传。</p>
 *
 * @author KC
 */
public class DimensionAwareEmbeddingModel implements EmbeddingModel {

    private final EmbeddingModel delegate;
    private final int dimensions;

    public DimensionAwareEmbeddingModel(EmbeddingModel delegate, int dimensions) {
        this.delegate = delegate;
        this.dimensions = dimensions;
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        return delegate.call(request);
    }

    @Override
    public float[] embed(Document document) {
        return delegate.embed(document);
    }

    @Override
    public int dimensions() {
        return dimensions;
    }
}
