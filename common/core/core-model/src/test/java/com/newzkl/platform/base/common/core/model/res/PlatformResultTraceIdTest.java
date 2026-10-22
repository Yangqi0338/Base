package com.newzkl.platform.base.common.core.model.res;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link PlatformResult} traceId 回填测试
 *
 * @author KC
 */
@DisplayName("PlatformResult traceId")
class PlatformResultTraceIdTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    @DisplayName("请求上下文存在 traceId 时回填")
    void successCarriesTraceId() {
        MDC.put("traceId", "trace-001");
        assertEquals("trace-001", PlatformResult.success("ok").getTraceId());
        assertEquals("trace-001", PlatformResult.fail("bad").getTraceId());
    }

    @Test
    @DisplayName("非请求上下文不回填")
    void noTraceIdOutsideRequest() {
        assertNull(PlatformResult.success("ok").getTraceId());
    }
}
