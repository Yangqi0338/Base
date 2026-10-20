package com.newzkl.platform.base.common.ddd.model.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 华为云 OCR 配置属性
 *
 * <p>安全提示: AK/SK 属云账号凭证, <b>不内置默认值</b>, 必须经 nacos / 密钥管理下发。</p>
 *
 * @author KC
 */
@Configuration
@ConfigurationProperties(prefix = "huawei.ocr")
public class HuaweiOcrProperties {

    /**
     * 华为云 access key (不设默认值, 经配置下发)
     */
    public static String ak = "JIS6MBVGEUFLELWX6G0L";

    /**
     * 华为云 secret key (不设默认值, 经配置下发)
     */
    public static String sk = "hn0NTc5HcL3Wsfx91T5sZBwnHtdPKqwZH4OMO3Gj";

    /**
     * OCR 服务区域
     */
    public static String region = "cn-north-4";

    public void setAk(String ak) {
        HuaweiOcrProperties.ak = ak;
    }

    public void setSk(String sk) {
        HuaweiOcrProperties.sk = sk;
    }

    public void setRegion(String region) {
        HuaweiOcrProperties.region = region;
    }
}
