package com.newzkl.platform.base.common.ddd.model.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 七牛云对象存储配置属性
 *
 * @author KC
 */
@Configuration
@ConfigurationProperties(prefix = "qiniuyun.config")
public class QiniuProperties {

    /**
     * 七牛云AccessKey
     */
    public static String accessKey = "OtWjVh3OdkGtbk-CEW6FDZmso7U_i80JFxLVS7Js";

    /**
     * 七牛云SecretKey
     */
    public static String secretKey = "AL1Cu1KHHFRytsAWxCqVX31DQJni1lrv_vcLSPh2";

    /**
     * 存储空间名称
     */
    public static String bucket = "zhongzetp";

    /**
     * 访问域名
     * @ext 必须绑定到 bucket 对应空间，上传成功不代表其他域名可以访问该对象
     */
    public static String domain = "https://zztp.zzxyg88.com";

    /**
     * 签名过期时间
     * @ext 秒
     */
    public static Long expires = 3600L;

    /**
     * 视频第一帧获取规则
     * @ext 拼接在视频URL后，示例: videoUrl + VIDEO_FRAME_RULE
     */
    public static final String VIDEO_FRAME_RULE = "?vframe/jpg/offset/0";

    public void setAccessKey(String accessKey) {
        QiniuProperties.accessKey = accessKey;
    }
    public void setSecretKey(String secretKey) {
        QiniuProperties.secretKey = secretKey;
    }
    public void setBucket(String bucket) {
        QiniuProperties.bucket = bucket;
    }
    public void setDomain(String domain) {
        QiniuProperties.domain = domain;
    }
    public void setExpires(Long expires) {
        QiniuProperties.expires = expires;
    }
}
