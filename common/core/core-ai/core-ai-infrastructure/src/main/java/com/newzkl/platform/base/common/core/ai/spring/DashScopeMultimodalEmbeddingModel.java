package com.newzkl.platform.base.common.core.ai.spring;

import com.alibaba.dashscope.embeddings.MultiModalEmbedding;
import com.alibaba.dashscope.embeddings.MultiModalEmbeddingItemBase;
import com.alibaba.dashscope.embeddings.MultiModalEmbeddingItemImage;
import com.alibaba.dashscope.embeddings.MultiModalEmbeddingItemText;
import com.alibaba.dashscope.embeddings.MultiModalEmbeddingParam;
import com.alibaba.dashscope.embeddings.MultiModalEmbeddingResult;
import com.alibaba.dashscope.embeddings.MultiModalEmbeddingResultItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * 百炼多模态向量模型（DashScope 原生 API，支持文本 + 图片 URL 输入）
 *
 * <p>spring-ai-alibaba 1.0.0.x 只有文本向量封装（{@code DashScopeEmbeddingModel}），
 * 无多模态向量封装，故直接基于 dashscope-sdk-java 的 {@link MultiModalEmbedding} 实现。
 * 文本与图片向量落在同一语义空间，可跨模态检索（以文搜图）。
 *
 * <p>注意：qwen2.5-vl-embedding 仅支持融合向量，单次请求每种模态最多 1 条，
 * 批量输入逐条调用。
 *
 * @author KC
 */
@Slf4j
public class DashScopeMultimodalEmbeddingModel implements EmbeddingModel {

    private final MultiModalEmbedding client;
    private final String apiKey;
    private final String model;
    private final int dimension;

    /**
     * @param baseUrl   DashScope 原生 API 地址（业务空间形如 {@code https://{workspaceId}.cn-beijing.maas.aliyuncs.com/api/v1}，
     *                  不是 compatible-mode 端点）
     * @param apiKey    百炼 API Key
     * @param model     多模态向量模型名（如 qwen2.5-vl-embedding）
     * @param dimension 向量维度（qwen2.5-vl-embedding 支持 2048/1024/768/512，默认 1024）
     */
    public DashScopeMultimodalEmbeddingModel(String baseUrl, String apiKey, String model, int dimension) {
        if (baseUrl != null && baseUrl.contains("compatible-mode")) {
            // DashScope 原生 SDK 会在 baseUrl 后拼 /services/embeddings/multimodal-embedding/...，
            // compatible-mode 端点下没有该路径，运行期必然 404，启动期直接报错给出明确指引
            throw new IllegalArgumentException(
                    "多模态向量必须走 DashScope 原生 API（形如 https://dashscope.aliyuncs.com/api/v1 或"
                            + " https://{workspaceId}.cn-beijing.maas.aliyuncs.com/api/v1），"
                            + "compatible-mode 端点不支持图片向量化: " + baseUrl);
        }
        this.client = new MultiModalEmbedding(baseUrl);
        this.apiKey = apiKey;
        this.model = model;
        this.dimension = dimension;
    }

    /**
     * 文本转向量（Spring AI EmbeddingModel 协议，供 VectorStore 等组件调用）
     */
    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<Embedding> data = new ArrayList<>();
        int index = 0;
        for (String text : request.getInstructions()) {
            data.add(new Embedding(embedOne(new MultiModalEmbeddingItemText(text)), index++));
        }
        return new EmbeddingResponse(data);
    }

    /**
     * 文档转向量（Spring AI EmbeddingModel 协议，取文档文本内容；图片请用 {@link #embedImage}）
     */
    @Override
    public float[] embed(Document document) {
        return embedOne(new MultiModalEmbeddingItemText(document.getText()));
    }

    /**
     * 图片转向量（图片 URL 或 Base64 Data URI）
     */
    public float[] embedImage(String imageUrl) {
        return embedOne(new MultiModalEmbeddingItemImage(imageUrl));
    }

    /**
     * 批量图片转向量（qwen2.5-vl-embedding 单次请求仅 1 张图，逐张调用）
     */
    public List<float[]> embedImages(List<String> imageUrls) {
        List<float[]> result = new ArrayList<>(imageUrls.size());
        for (String url : imageUrls) {
            result.add(embedImage(url));
        }
        return result;
    }

    @Override
    public int dimensions() {
        return dimension;
    }

    private float[] embedOne(MultiModalEmbeddingItemBase item) {
        MultiModalEmbeddingParam param = MultiModalEmbeddingParam.builder()
                .apiKey(apiKey)
                .model(model)
                .contents(List.of(item))
                .parameter("dimension", dimension)
                .build();
        try {
            MultiModalEmbeddingResult result = client.call(param);
            List<MultiModalEmbeddingResultItem> embeddings = result.getOutput().getEmbeddings();
            if (embeddings == null || embeddings.isEmpty() || embeddings.get(0).getEmbedding() == null) {
                throw new IllegalStateException("百炼多模态向量返回为空: model=" + model);
            }
            List<Double> vector = embeddings.get(0).getEmbedding();
            float[] out = new float[vector.size()];
            for (int i = 0; i < vector.size(); i++) {
                out[i] = vector.get(i).floatValue();
            }
            return out;
        } catch (Exception e) {
            throw new IllegalStateException("百炼多模态向量调用失败: model=" + model + ", " + e.getMessage(), e);
        }
    }
}
