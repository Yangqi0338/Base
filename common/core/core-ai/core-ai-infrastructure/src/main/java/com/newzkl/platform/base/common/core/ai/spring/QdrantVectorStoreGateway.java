package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.config.QdrantProperties;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import io.qdrant.client.PointIdFactory;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.QdrantGrpcClient;
import io.qdrant.client.ValueFactory;
import io.qdrant.client.VectorFactory;
import io.qdrant.client.VectorsFactory;
import io.qdrant.client.grpc.JsonWithInt;
import io.qdrant.client.grpc.Points;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.ai.vectorstore.qdrant.QdrantVectorStore;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

/**
 * Qdrant 实现的 VectorStoreGateway
 *
 * <p>支持不同 collection 绑定不同 EmbeddingModel：
 * - spu_posts → 多模态向量模型（qwen2.5-vl-embedding，文本和图片同一向量空间，支持以文搜图）
 * - user_think_posts → 文本向量模型（qwen3.7-text-embedding-flash）
 *
 * <p>文本与图片入库均绕开 Spring AI 的 QdrantVectorStore，用 collection 绑定的模型算出向量后
 * 经 QdrantClient 原生 upsert：一是 Spring AI 只接受文本、无法入库图片，
 * 二是它把 Long 元数据写成字符串，会让文本点与图片点的数值字段类型不一致，
 * 导致范围/IN 过滤对文本点失效
 *
 * <p>两类点共用同一套口径：point id 用 {@code UUID.nameUUIDFromBytes} 由业务 id 派生，
 * payload 带 {@code _id}（业务 id）与 {@code doc_content}（文本原文或图片 URL）
 *
 * @author KC
 */
public class QdrantVectorStoreGateway implements VectorStoreGateway {

    /** Qdrant 写操作超时
     */
    private static final Duration API_TIMEOUT = Duration.ofSeconds(30);

    private final Map<String, QdrantVectorStore> storeMap = new HashMap<>();
    private final Map<String, EmbeddingModel> collectionModelMap = new HashMap<>();
    private final QdrantClient qdrantClient;
    private final EmbeddingModel defaultEmbeddingModel;
    private final DashScopeMultimodalEmbeddingModel imageEmbedder;
    private final boolean initializeSchema;

    public QdrantVectorStoreGateway(QdrantProperties properties, EmbeddingModel defaultModel,
                                     Map<String, EmbeddingModel> collectionModels,
                                     DashScopeMultimodalEmbeddingModel imageEmbedder) {
        this.defaultEmbeddingModel = defaultModel;
        this.imageEmbedder = imageEmbedder;
        this.initializeSchema = properties.initializeSchema();
        if (collectionModels != null) {
            this.collectionModelMap.putAll(collectionModels);
        }
        QdrantGrpcClient.Builder grpcBuilder = QdrantGrpcClient.newBuilder(
                properties.host(),
                properties.grpcPort(),
                properties.tlsEnabled()
        );
        if (properties.apiKey() != null && !properties.apiKey().isBlank()) {
            grpcBuilder.withApiKey(properties.apiKey());
        }
        this.qdrantClient = new QdrantClient(grpcBuilder.build());
    }

    public QdrantVectorStoreGateway(QdrantProperties properties, EmbeddingModel defaultModel,
                                     Map<String, EmbeddingModel> collectionModels) {
        this(properties, defaultModel, collectionModels, null);
    }

    public QdrantVectorStoreGateway(QdrantProperties properties, EmbeddingModel defaultModel) {
        this(properties, defaultModel, Map.of(), null);
    }

    private EmbeddingModel getModelForCollection(String collection) {
        return collectionModelMap.getOrDefault(collection, defaultEmbeddingModel);
    }

    private QdrantVectorStore buildStore(String collection) {
        EmbeddingModel model = getModelForCollection(collection);
        return QdrantVectorStore.builder(qdrantClient, model)
                .collectionName(collection)
                .initializeSchema(initializeSchema)
                .build();
    }

    private QdrantVectorStore getStore(String collection) {
        return storeMap.computeIfAbsent(collection, this::buildStore);
    }

    @Override
    public void add(String collection, List<String> texts, Map<String, Object> metadata, List<String> ids) {
        if (texts.size() != ids.size()) {
            throw new IllegalArgumentException("texts 与 ids 数量不一致");
        }
        // 绕开 Spring AI 的 QdrantVectorStore：它把 Long 元数据写成字符串，
        // 会导致同一采集内文本点与图片点类型不一致，数值过滤（范围/IN）对文本点失效
        List<float[]> vectors = embedTexts(collection, texts);
        List<Points.PointStruct> points = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Map<String, Object> meta = new HashMap<>(metadata);
            meta.put("_id", ids.get(i));
            meta.put("doc_content", texts.get(i));
            points.add(Points.PointStruct.newBuilder()
                    .setId(PointIdFactory.id(UUID.nameUUIDFromBytes(ids.get(i).getBytes(StandardCharsets.UTF_8))))
                    .setVectors(VectorsFactory.vectors(VectorFactory.vector(toFloatList(vectors.get(i)))))
                    .putAllPayload(toPayload(meta))
                    .build());
        }
        try {
            qdrantClient.upsertAsync(collection, points).get();
        } catch (Exception e) {
            throw new IllegalStateException("Qdrant 文本向量入库失败: collection=" + collection + ", " + e.getMessage(), e);
        }
    }

    /**
     * 文本转向量（用 collection 绑定的 EmbeddingModel，与检索侧同一模型）
     */
    private List<float[]> embedTexts(String collection, List<String> texts) {
        return getModelForCollection(collection).embed(texts);
    }

    @Override
    public void addImages(String collection, List<String> imageUrls, Map<String, Object> metadata, List<String> ids) {
        if (imageEmbedder == null) {
            throw new IllegalStateException("图片 Embedding 未配置（platform.ai.embedding-image.*）");
        }
        if (imageUrls.size() != ids.size()) {
            throw new IllegalArgumentException("imageUrls 与 ids 数量不一致");
        }
        List<float[]> vectors = imageEmbedder.embedImages(imageUrls);
        List<Points.PointStruct> points = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Map<String, Object> meta = new HashMap<>(metadata);
            meta.put("_id", ids.get(i));
            meta.put("doc_content", imageUrls.get(i));
            points.add(Points.PointStruct.newBuilder()
                    .setId(PointIdFactory.id(UUID.nameUUIDFromBytes(ids.get(i).getBytes(StandardCharsets.UTF_8))))
                    .setVectors(VectorsFactory.vectors(VectorFactory.vector(toFloatList(vectors.get(i)))))
                    .putAllPayload(toPayload(meta))
                    .build());
        }
        try {
            qdrantClient.upsertAsync(collection, points).get();
        } catch (Exception e) {
            throw new IllegalStateException("Qdrant 图片向量入库失败: collection=" + collection + ", " + e.getMessage(), e);
        }
    }

    /**
     * 改写已有文档的元数据（用 Qdrant setPayload 覆盖指定键，null 值走 deletePayload 清键）
     *
     * <p>点 ID 派生口径与文本、图片入库完全一致，否则补丁会落到不存在的点上且静默无效果</p>
     *
     * @param collection 集合名
     * @param ids        文档 ID 列表（业务 ID 口径）
     * @param metadata   待改写或删除的元数据
     */
    @Override
    public void updateMetadata(String collection, List<String> ids, Map<String, Object> metadata) {
        if (ids == null || ids.isEmpty() || metadata == null || metadata.isEmpty()) {
            return;
        }
        List<Points.PointId> pointIds = ids.stream()
                .map(id -> PointIdFactory.id(UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8))))
                .toList();
        Map<String, JsonWithInt.Value> patch = new HashMap<>();
        List<String> deleteKeys = new ArrayList<>();
        metadata.forEach((key, value) -> {
            if (value == null) {
                deleteKeys.add(key);
            } else {
                patch.put(key, toPayloadValue(value));
            }
        });
        try {
            if (!patch.isEmpty()) {
                qdrantClient.setPayloadAsync(collection, patch, pointIds, true,
                        Points.WriteOrderingType.Strong, API_TIMEOUT).get();
            }
            if (!deleteKeys.isEmpty()) {
                qdrantClient.deletePayloadAsync(collection, deleteKeys, pointIds, true,
                        Points.WriteOrderingType.Strong, API_TIMEOUT).get();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Qdrant 元数据改写失败: collection=" + collection + ", " + e.getMessage(), e);
        }
    }

    private static List<Float> toFloatList(float[] vector) {
        List<Float> list = new ArrayList<>(vector.length);
        for (float v : vector) {
            list.add(v);
        }
        return list;
    }

    private static Map<String, JsonWithInt.Value> toPayload(Map<String, Object> metadata) {
        Map<String, JsonWithInt.Value> payload = new HashMap<>();
        metadata.forEach((k, v) -> payload.put(k, toPayloadValue(v)));
        return payload;
    }

    private static JsonWithInt.Value toPayloadValue(Object value) {
        if (value instanceof Boolean b) {
            return ValueFactory.value(b);
        }
        if (value instanceof Double || value instanceof Float) {
            return ValueFactory.value(((Number) value).doubleValue());
        }
        if (value instanceof Number n) {
            return ValueFactory.value(n.longValue());
        }
        return ValueFactory.value(String.valueOf(value));
    }

    @Override
    public List<VectorSearchResult> search(String collection, String query, int topK) {
        return search(collection, query, topK, Map.of());
    }

    @Override
    public List<VectorSearchResult> search(String collection, String query, int topK, Map<String, Object> filter) {
        QdrantVectorStore store = getStore(collection);
        SearchRequest.Builder builder = SearchRequest.builder()
                .query(query)
                .topK(topK);
        if (filter != null && !filter.isEmpty()) {
            builder.filterExpression(buildFilterExpression(filter));
        }
        List<Document> results = store.similaritySearch(builder.build());
        return results.stream()
                .map(doc -> new VectorSearchResult(
                        // 优先返回 payload 里的业务 id（_id），退化到 Qdrant point id（派生 UUID）
                        doc.getMetadata().getOrDefault("_id", doc.getId()).toString(),
                        doc.getText(),
                        doc.getScore() != null ? doc.getScore() : 0.0,
                        doc.getMetadata()
                ))
                .toList();
    }

    /**
     * 过滤协议转 Filter 表达式（key = payload 字段名，多 key AND 组合）
     *
     * <p>value 三种形态：普通值→等值；Map（$gte/$lte/$gt/$lt/$ne）→范围与不等；Collection→in</p>
     */
    private Filter.Expression buildFilterExpression(Map<String, Object> filter) {
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        FilterExpressionBuilder.Op root = null;
        for (Map.Entry<String, Object> entry : filter.entrySet()) {
            FilterExpressionBuilder.Op cond = toCondition(b, entry.getKey(), entry.getValue());
            if (cond == null) continue;
            root = root == null ? cond : b.and(root, cond);
        }
        if (root == null) {
            throw new IllegalArgumentException("过滤条件全部无效: " + filter);
        }
        return root.build();
    }

    /**
     * 单个过滤项 → 条件表达式（形态见 {@link #buildFilterExpression}，无法识别返回 null）
     */
    private FilterExpressionBuilder.Op toCondition(FilterExpressionBuilder b, String key, Object value) {
        if (value == null) return null;
        if (value instanceof Map<?, ?> ops) {
            FilterExpressionBuilder.Op op = null;
            for (Map.Entry<?, ?> e : ops.entrySet()) {
                FilterExpressionBuilder.Op single = switch (String.valueOf(e.getKey())) {
                    case "$gte" -> b.gte(key, e.getValue());
                    case "$lte" -> b.lte(key, e.getValue());
                    case "$gt" -> b.gt(key, e.getValue());
                    case "$lt" -> b.lt(key, e.getValue());
                    case "$ne" -> b.ne(key, e.getValue());
                    default -> null;
                };
                if (single == null) continue;
                op = op == null ? single : b.and(op, single);
            }
            return op;
        }
        if (value instanceof Collection<?> coll) {
            // Builder 只收 Object.../List<Object>，Collection 统一转 List
            return b.in(key, new ArrayList<Object>(coll));
        }
        return b.eq(key, value);
    }

    @Override
    public void delete(String collection, List<String> ids) {
        QdrantVectorStore store = getStore(collection);
        store.delete(ids.stream().map(QdrantVectorStoreGateway::toUuidString).toList());
    }

    private static String toUuidString(String id) {
        return UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
