package com.newzkl.platform.base.common.core.ai.gateway;

import java.util.List;

/**
 * AI Embedding 网关 SPI（占位，后续 RAG 时实现）
 *
 * @author KC
 */
public interface AiEmbeddingGateway {

    /**
     * 文本转向量
     *
     * @param texts 文本列表
     * @param model 模型名（可选）
     * @return 向量列表（每个文本对应一个 float[]）
     */
    List<float[]> embed(List<String> texts, String model);

    /**
     * 图片转向量（多模态模型，与图片模型的文本向量同空间，支持以文搜图）
     *
     * @param imageUrls 图片 URL 列表（需公网可访问，或 Base64 Data URI）
     * @return 向量列表（每张图片对应一个 float[]）
     */
    List<float[]> embedImages(List<String> imageUrls);
}
