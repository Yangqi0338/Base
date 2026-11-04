package com.newzkl.platform.base.biz.content.domain.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 蝉妈妈数据源配置
 *
 * <p>手机号与短信验证码只从 Nacos 或环境变量注入, 代码不提供默认值</p>
 *
 * @author KC
 */
@Configuration
@ConfigurationProperties(prefix = "platform.chanmama")
public class ChanmamaProperties {

    /**
     * 上游服务地址
     */
    public static String baseUrl = "https://api-service.chanmama.com";

    /**
     * 上游 CAS 服务地址
     */
    public static String casBaseUrl = "https://passport.chanmama.com";

    /**
     * 上游客户端哈希
     */
    public static String clientHash = "833650864c1c57625bada6978d3564f13f2675ef";

    /**
     * 上游客户端标识
     * @ext 可选, 留空则不发 X-Client-Id; 上游强校验时从浏览器复制
     */
    public static String clientId;

    /**
     * 短信验证码
     * @ext 一次性, 每次触发重新配置
     */
    public static String smsCode;

    /**
     * 登录手机号
     */
    public static String username;

    /**
     * 登录态缓存时长
     * @ext 秒, JWT 无 exp 时兜底
     */
    public static long tokenTtlSeconds = 3600L;

    public void setBaseUrl(String baseUrl) {
        ChanmamaProperties.baseUrl = baseUrl;
    }

    public void setCasBaseUrl(String casBaseUrl) {
        ChanmamaProperties.casBaseUrl = casBaseUrl;
    }

    public void setClientHash(String clientHash) {
        ChanmamaProperties.clientHash = clientHash;
    }

    public void setClientId(String clientId) {
        ChanmamaProperties.clientId = clientId;
    }

    public void setSmsCode(String smsCode) {
        ChanmamaProperties.smsCode = smsCode;
    }

    public void setUsername(String username) {
        ChanmamaProperties.username = username;
    }

    public void setTokenTtlSeconds(long tokenTtlSeconds) {
        ChanmamaProperties.tokenTtlSeconds = tokenTtlSeconds;
    }
}
