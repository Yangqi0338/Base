package com.newzkl.platform.base.common.core.ai.gateway;

import java.util.List;
import java.util.Map;

/**
 * 向量存储网关 SPI（biz 层只依赖此接口，不 import Qdrant/Spring AI）
 *
 * @author KC
 */
public interface VectorStoreGateway {

    /**
     * 存储文档向量
     *
     * @param collection 集合名（如 spu_posts）
     * @param texts      文本列表（将被 Embedding 为向量）
     * @param metadata   元数据（每条文档共享）
     * @param ids        文档 ID 列表（与 texts 一一对应）
     */
    void add(String collection, List<String> texts, Map<String, Object> metadata, List<String> ids);

    /**
     * 相似性检索
     *
     * @param collection 集合名
     * @param query      查询文本
     * @param topK       返回数量
     * @return 匹配结果（content + score + metadata）
     */
    List<VectorSearchResult> search(String collection, String query, int topK);

    /**
     * 带过滤的相似性检索
     *
     * @param collection 集合名
     * @param query      查询文本
     * @param topK       返回数量
     * @param filter     过滤条件（key-value，Qdrant payload 过滤）
     * @return 匹配结果
     */
    List<VectorSearchResult> search(String collection, String query, int topK, Map<String, Object> filter);

    /**
     * 删除文档
     *
     * @param collection 集合名
     * @param ids        文档 ID 列表
     */
    void delete(String collection, List<String> ids);

    /**
     * 向量检索结果
     *
     * @param id       文档 ID
     * @param content  文本内容
     * @param score    相似度分数（0~1，越高越相似）
     * @param metadata 元数据
     */
    record VectorSearchResult(String id, String content, double score, Map<String, Object> metadata) {}
}