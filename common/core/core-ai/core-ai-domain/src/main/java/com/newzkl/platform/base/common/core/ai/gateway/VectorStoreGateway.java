package com.newzkl.platform.base.common.core.ai.gateway;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 向量存储网关 SPI（biz 层只依赖此接口，不 import Qdrant/Spring AI）
 *
 * @author KC
 */
public interface VectorStoreGateway {

    /**
     * 存储文档（自动 Embedding 后入库，内部用 collection 绑定的 EmbeddingModel）
     *
     * @param collection 集合名
     * @param texts      文本列表
     * @param metadata   元数据
     * @param ids        文档 ID 列表
     */
    void add(String collection, List<String> texts, Map<String, Object> metadata, List<String> ids);

    /**
     * 存储图片（多模态模型 Embedding 后入库，与 collection 内的文本向量同空间，支持以文搜图）
     *
     * @param collection 集合名（其绑定模型必须是多模态模型，如 spu_posts → qwen2.5-vl-embedding）
     * @param imageUrls  图片 URL 列表（需公网可访问）
     * @param metadata   元数据
     * @param ids        文档 ID 列表
     */
    void addImages(String collection, List<String> imageUrls, Map<String, Object> metadata, List<String> ids);

    /**
     * 相似性检索（自动 Embedding 查询文本，用 collection 绑定的 EmbeddingModel）
     *
     * @param collection 集合名
     * @param query      查询文本
     * @param topK       返回数量
     * @return 匹配结果
     */
    List<VectorSearchResult> search(String collection, String query, int topK);

    /**
     * 带过滤的相似性检索
     */
    List<VectorSearchResult> search(String collection, String query, int topK, Map<String, Object> filter);

    /**
     * 批量判定文档是否存在（只回标识不回内容，供入库前查重）
     *
     * @param collection 集合名
     * @param ids        待判定的文档 ID 列表
     * @return 已存在的文档 ID 子集，入参为空返回空集合
     */
    Set<String> existingIds(String collection, Collection<String> ids);

    /**
     * 删除文档
     */
    void delete(String collection, List<String> ids);

    /**
     * 向量检索结果
     */
    record VectorSearchResult(String id, String content, double score, Map<String, Object> metadata) {}
}
