package com.newzkl.platform.base.biz.ai.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 图像生成提交转存所用的阿里云 OSS 配置
 *
 * <p>供应商仅认阿里云 OSS 地址, 提交前把平台图片转存到该空间</p>
 */
@Configuration
@ConfigurationProperties(prefix = "platform.ai.productimg.oss")
public class AiProductimgOssProperties {

    /**
     * 访问端点
     * @ext 形如 oss-cn-beijing.aliyuncs.com
     */
    public static String endpoint;

    /**
     * 访问密钥 ID
     */
    public static String accessKeyId;

    /**
     * 访问密钥 Secret
     */
    public static String accessKeySecret;

    /**
     * 存储空间名称
     */
    public static String bucket;

    public void setEndpoint(String value) { endpoint = value; }
    public void setAccessKeyId(String value) { accessKeyId = value; }
    public void setAccessKeySecret(String value) { accessKeySecret = value; }
    public void setBucket(String value) { bucket = value; }
}
