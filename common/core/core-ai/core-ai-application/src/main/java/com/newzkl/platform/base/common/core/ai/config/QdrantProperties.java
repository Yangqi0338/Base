package com.newzkl.platform.base.common.core.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Qdrant 向量存储配置
 *
 * @param host             Qdrant gRPC 地址
 * @param grpcPort         Qdrant gRPC 端口（默认 6334）
 * @param apiKey           Qdrant API Key（敏感）
 * @param tlsEnabled       是否启用 TLS（默认 false）
 * @param collectionName   默认集合名
 * @param timeoutSeconds   请求超时秒数（默认 5）
 * @param initializeSchema 是否自动创建 collection（生产建议 false）
 * @author KC
 */
@ConfigurationProperties(prefix = "platform.ai.qdrant")
public record QdrantProperties(
        String host,
        int grpcPort,
        String apiKey,
        boolean tlsEnabled,
        String collectionName,
        int timeoutSeconds,
        boolean initializeSchema
) {
    public QdrantProperties {
        if (host == null) host = "124.71.146.154";
        if (grpcPort == 0) grpcPort = 6334;
        if (tlsEnabled == false) tlsEnabled = false;
        if (collectionName == null) collectionName = "supply_demand_posts";
        if (timeoutSeconds == 0) timeoutSeconds = 5;
    }
}
