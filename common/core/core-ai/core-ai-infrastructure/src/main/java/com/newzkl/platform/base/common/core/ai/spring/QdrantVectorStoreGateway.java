package com.newzkl.platform.base.common.core.ai.spring;

import com.newzkl.platform.base.common.core.ai.config.QdrantProperties;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import io.qdrant.client.QdrantClient;
import io.qdrant.client.QdrantGrpcClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.qdrant.QdrantVectorStore;

import java.util.*;

/**
 * Qdrant 实现的 VectorStoreGateway
 *
 * <p>使用 Spring AI 的 QdrantVectorStore，内部自动调用 EmbeddingModel 生成向量。
 * biz 层通过 VectorStoreGateway SPI 操作，不直接依赖 Qdrant 客户端。</p>
 *
 * @author KC
 */
public class QdrantVectorStoreGateway implements VectorStoreGateway {

    private final Map<String, QdrantVectorStore> storeMap = new HashMap<>();
    private final QdrantClient qdrantClient;
    private final EmbeddingModel embeddingModel;
    private final boolean initializeSchema;

    public QdrantVectorStoreGateway(QdrantProperties properties, EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
        this.initializeSchema = properties.initializeSchema();
        this.qdrantClient = new QdrantClient(
                QdrantGrpcClient.newBuilder(
                        properties.host(),
                        properties.grpcPort(),
                        properties.tlsEnabled()
                ).build()
        );
    }

    private QdrantVectorStore buildStore(String collection) {
        return QdrantVectorStore.builder(qdrantClient, embeddingModel)
                .collectionName(collection)
                .initializeSchema(initializeSchema)
                .build();
    }

    private QdrantVectorStore getStore(String collection) {
        return storeMap.computeIfAbsent(collection, this::buildStore);
    }

    @Override
    public void add(String collection, List<String> texts, Map<String, Object> metadata, List<String> ids) {
        QdrantVectorStore store = getStore(collection);
        List<Document> documents = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            Map<String, Object> meta = new HashMap<>(metadata);
            meta.put("_id", ids.get(i));
            documents.add(new Document(ids.get(i), texts.get(i), meta));
        }
        store.add(documents);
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
        // TODO: 构建 filterExpression（后续迭代）
        List<Document> results = store.similaritySearch(builder.build());
        return results.stream()
                .map(doc -> new VectorSearchResult(
                        doc.getId(),
                        doc.getText(),
                        doc.getScore() != null ? doc.getScore() : 0.0,
                        doc.getMetadata()
                ))
                .toList();
    }

    @Override
    public void delete(String collection, List<String> ids) {
        QdrantVectorStore store = getStore(collection);
        store.delete(ids);
    }
}
