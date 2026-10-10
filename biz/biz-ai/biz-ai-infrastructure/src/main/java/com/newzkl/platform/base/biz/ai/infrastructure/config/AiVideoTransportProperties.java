package com.newzkl.platform.base.biz.ai.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 视频供应商连接配置
 */
@Configuration
@ConfigurationProperties(prefix = "platform.ai.video.transport")
public class AiVideoTransportProperties {
    /**
     * 供应商服务地址
     */
    public static String baseUrl = "https://aigenvideo.market.alicloudapi.com";
    /**
     * 供应商授权凭证
     */
    public static String appCode;

    public void setBaseUrl(String value) { baseUrl = value; }
    public void setAppCode(String value) { appCode = value; }
}
