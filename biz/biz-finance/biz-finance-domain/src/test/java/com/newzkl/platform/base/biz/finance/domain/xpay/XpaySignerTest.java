package com.newzkl.platform.base.biz.finance.domain.xpay;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 微信虚拟支付签名工具测试
 *
 * <p>期望值取自官方文档 2.6 参考脚本的断言向量, 算法漂移即失败</p>
 *
 * @author noah
 */
class XpaySignerTest {

    /**
     * 官方文档示例报文
     */
    private static final String DOC_BODY = "{\"openid\": \"xxx\", \"user_ip\": \"127.0.0.1\", \"env\": 0}";

    @Test
    @DisplayName("paySig 与官方文档向量一致")
    void paySigMatchesOfficialVector() {
        String paySig = XpaySigner.paySig("12345", "/xpay/query_user_balance", DOC_BODY);
        assertEquals("c37809f27c6d7fd1837ad2500a04512b66b34fd793a39a385fade56dca89a4b5", paySig);
    }

    @Test
    @DisplayName("用户态 signature 与官方文档向量一致")
    void signatureMatchesOfficialVector() {
        String signature = XpaySigner.signature("9hAb/NEYUlkaMBEsmFgzig==", DOC_BODY);
        assertEquals("089d9e8dc5d308977360c4b79ec600a93d736802802a807d634192328032f6c7", signature);
    }
}
