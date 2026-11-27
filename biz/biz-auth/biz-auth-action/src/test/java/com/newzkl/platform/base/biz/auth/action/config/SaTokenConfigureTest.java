package com.newzkl.platform.base.biz.auth.action.config;

import com.newzkl.platform.base.common.ddd.model.properties.AuthProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaTokenConfigureTest {

    private final SaTokenConfigure configure = new SaTokenConfigure();
    private final List<String> originalSkipUrl = AuthProperties.skipUrl;

    @AfterEach
    void restoreSkipUrl() {
        AuthProperties.skipUrl = originalSkipUrl;
    }

    @Test
    void wxappPatternOnlySkipsWxappRoutes() {
        AuthProperties.skipUrl = List.of("/wxapi/**");

        assertTrue(isSkipAuth("/wxapi/admin/video/getRecommendList"));
        assertTrue(isSkipAuth("/wxapi/distribution/getDistributionGoodsDetail"));
        assertTrue(isSkipAuth("/wxapi/store/store"));
        assertTrue(isSkipAuth("/wxapi/distribution/queryDistributions"));
        assertFalse(isSkipAuth("/admin/video/getRecommendList"));
        assertFalse(isSkipAuth("/distribution/getDistributionGoodsDetail"));
        assertFalse(isSkipAuth("/store/store"));
        assertFalse(isSkipAuth("/distribution/queryDistributions"));
    }

    @Test
    void wxappRouteIsNotSkippedWithoutConfiguration() {
        AuthProperties.skipUrl = List.of();

        assertFalse(isSkipAuth("/wxapi/admin/video/getRecommendList"));
    }

    private boolean isSkipAuth(String path) {
        return Boolean.TRUE.equals(ReflectionTestUtils.invokeMethod(configure, "isSkipAuth", path));
    }
}
