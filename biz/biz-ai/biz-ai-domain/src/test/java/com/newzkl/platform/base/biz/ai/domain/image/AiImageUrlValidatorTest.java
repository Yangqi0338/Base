package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 图片设计参考图地址校验测试
 */
class AiImageUrlValidatorTest {

    @Test
    void acceptsPublicHttpAndHttpsAddresses() {
        assertDoesNotThrow(() -> AiImageUrlValidator.validate("https://8.8.8.8/a.png"));
        assertDoesNotThrow(() -> AiImageUrlValidator.validate("http://[2001:4860:4860::8888]/a.png"));
    }

    @Test
    void rejectsNonHttpSchemeOrRelativeAddress() {
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("ftp://8.8.8.8/a.png"));
    }

    @Test
    void rejectsLocalhostAndPrivateTargets() {
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://localhost/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://127.0.0.1/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://10.0.0.1/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://172.16.0.1/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://192.168.1.1/a.png"));
        assertThrows(BusinessException.class,
                () -> AiImageUrlValidator.validate("https://169.254.169.254/latest/meta-data"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://100.64.0.1/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://0.0.0.0/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://224.0.0.1/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://[::1]/a.png"));
        assertThrows(BusinessException.class, () -> AiImageUrlValidator.validate("https://[fc00::1]/a.png"));
    }

    @Test
    void rejectsUserInfo() {
        assertThrows(BusinessException.class,
                () -> AiImageUrlValidator.validate("https://user:pass@8.8.8.8/a.png"));
    }
}
