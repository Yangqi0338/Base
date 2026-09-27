package com.newzkl.platform.base.common.core.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * AI 平台配置（平台级统一配置，与 SysProperties 同级）
 *
 * <p>配置前缀: {@code platform.ai}
 * <p>敏感字段（apiKey）放 Nacos {@code scm-ai.yml} 共享配置，运营可热更新;
 * 非敏感字段（model/baseUrl/timeout）放 application.yml 即可。
 *
 * @author KC
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "platform.ai")
public class AiProperties {

    // ==================== Chat（对话）====================

    /** Chat 中转站 base-url（含 /v1） */
    private String chatBaseUrl;

    /** Chat API Key（敏感，放 Nacos） */
    private String chatApiKey;

    /** Chat 默认模型名 */
    private String chatModel = "gpt-4o-mini";

    /** Chat 请求超时（秒） */
    private int chatTimeout = 60;

    // ==================== Image（生图，走蜂鸟 AI）====================

    /** 蜂鸟 AI base-url */
    private String fengniaoBaseUrl = "https://api.fengniaoai.com";

    /** 蜂鸟 AI Project ID（敏感，放 Nacos） */
    private String fengniaoProjectId;

    /** 蜂鸟 AI API Key（敏感，放 Nacos） */
    private String fengniaoApiKey;

    // ==================== Image（生图，走绘蛙/阿里云市场）====================

    /** 绘蛙生图 base-url */
    private String huiwaBaseUrl = "https://genimage.market.alicloudapi.com";

    /** 绘蛙 APPCODE（敏感，放 Nacos） */
    private String huiwaAppCode;

    /** 场景图单张售价（元） */
    private String imageSceneUnitPrice = "0.60";

    /** 场景图单张成本（元） */
    private String imageSceneUnitCost = "0.30";

    /** 套图非A+图单张售价（元） */
    private String imageSuitUnitPrice = "0.60";

    /** 套图非A+图单张成本（元） */
    private String imageSuitUnitCost = "0.30";

    /** A+图单张售价（元） */
    private String imageAplusUnitPrice = "0.80";

    /** A+图单张成本（元） */
    private String imageAplusUnitCost = "0.40";

    /** 生图未出图判定超时的秒数（超过则置失败并返还营销金） */
    private long imageTimeoutSeconds = 1800;

    // ==================== Embedding（向量化）====================

    /** Embedding 默认模型名（与 spring.ai.openai.embedding.options.model 同步，供业务层读取） */
    private String embeddingModel = "text-embedding-v3";

    /** Embedding 维度（与 spring.ai.openai.embedding.options.dimensions 同步） */
    private int embeddingDimension = 1024;

    // ==================== Qdrant 向量库 ====================

    /** Qdrant gRPC 地址 */
    private String qdrantHost = "124.71.146.154";

    /** Qdrant gRPC 端口 */
    private int qdrantPort = 6334;

    /** Qdrant API Key（敏感，放 Nacos） */
    private String qdrantApiKey;

    /** 是否自动初始化 collection schema（生产建议 false） */
    private boolean qdrantInitializeSchema = false;

    // ==================== SSE ====================

    /** SSE 超时（毫秒） */
    private long sseTimeoutMs = 120_000L;

    // ==================== 提示词（按身份+模块路由）====================

    /**
     * 提示词路由表（key=agentType，value=提示词模板路径或内联提示词）
     * 运营可在 Nacos 热更新提示词内容
     */
    private Map<String, String> prompts;

    /**
     * 获取指定 agentType 的提示词（Nacos 热更新友好）
     */
    public String getPrompt(String agentType) {
        return prompts != null ? prompts.get(agentType) : null;
    }
}
