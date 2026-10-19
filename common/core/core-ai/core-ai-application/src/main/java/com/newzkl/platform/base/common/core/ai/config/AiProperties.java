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

    // ==================== Image（生图）====================

    /**
     * 商品图像生成 base-url
     */
    private String productimgBaseUrl = "https://productimg.market.alicloudapi.com";

    /**
     * 商品图像生成 APPCODE
     * @ext 敏感, 放 Nacos
     */
    private String productimgAppCode;

    /**
     * 商品图像生成提交前转存所用的阿里云 OSS 端点
     * @ext 形如 oss-cn-beijing.aliyuncs.com
     */
    private String productimgOssEndpoint;

    /**
     * 商品图像生成转存所用的阿里云 OSS 访问密钥 ID
     * @ext 敏感, 放 Nacos
     */
    private String productimgOssAccessKeyId;

    /**
     * 商品图像生成转存所用的阿里云 OSS 访问密钥 Secret
     * @ext 敏感, 放 Nacos
     */
    private String productimgOssAccessKeySecret;

    /**
     * 商品图像生成转存所用的阿里云 OSS 地域
     * @ext V4 签名必填, 如 cn-beijing
     */
    private String productimgOssRegion = "cn-beijing";

    /**
     * 商品图像生成转存所用的阿里云 OSS 空间名称
     */
    private String productimgOssBucket;

    /**
     * 生图未出图判定超时的秒数
     * @ext 超过则置失败并告警, 不返还营销金
     */
    private long imageTimeoutSeconds = 1800;

    // ==================== Video（生视频）====================

    /**
     * 视频供应商 base-url
     */
    private String videoBaseUrl = "https://showvideos.market.alicloudapi.com";

    /**
     * 视频供应商 APPCODE
     * @ext 敏感, 放 Nacos
     */
    private String videoAppCode;

    /**
     * 视频供应商查询间隔
     */
    private int videoPollSeconds = 30;

    /**
     * 视频首次提交租约时长
     */
    private int videoLeaseSeconds = 900;

    /**
     * 视频轮询批次
     */
    private int videoBatchSize = 20;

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
