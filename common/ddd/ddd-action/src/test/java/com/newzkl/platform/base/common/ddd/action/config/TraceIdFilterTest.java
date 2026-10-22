package com.newzkl.platform.base.common.ddd.action.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link TraceIdFilter} 行为测试
 *
 * @author KC
 */
@DisplayName("traceId 过滤器")
class TraceIdFilterTest {

    private final TraceIdFilter filter = new TraceIdFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    @DisplayName("复用 X-Request-Id, 写入 MDC/响应头并在结束后清理")
    void reusesRequestIdAndClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(new MockServletContext());
        request.addHeader(TraceIdFilter.REQUEST_ID_HEADER, "req-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> inChain = new AtomicReference<>();
        FilterChain chain = (req, res) -> inChain.set(MDC.get(TraceIdFilter.TRACE_ID));

        filter.doFilter(request, response, chain);

        assertEquals("req-123", inChain.get());
        assertEquals("req-123", response.getHeader(TraceIdFilter.TRACE_HEADER));
        assertNull(MDC.get(TraceIdFilter.TRACE_ID));
    }

    @Test
    @DisplayName("无请求头时生成 32 位 traceId")
    void generatesTraceIdWhenMissing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(new MockServletContext());
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> inChain = new AtomicReference<>();
        FilterChain chain = (req, res) -> inChain.set(MDC.get(TraceIdFilter.TRACE_ID));

        filter.doFilter(request, response, chain);

        String traceId = inChain.get();
        assertFalse(traceId == null || traceId.isBlank());
        assertEquals(32, traceId.length());
        assertEquals(traceId, response.getHeader(TraceIdFilter.TRACE_HEADER));
    }

    @Test
    @DisplayName("非法请求头不落日志, 改为生成")
    void rejectsInvalidRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(new MockServletContext());
        request.addHeader(TraceIdFilter.REQUEST_ID_HEADER, "bad\nvalue");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> inChain = new AtomicReference<>();
        FilterChain chain = (req, res) -> inChain.set(MDC.get(TraceIdFilter.TRACE_ID));

        filter.doFilter(request, response, chain);

        assertFalse(inChain.get().contains("\n"));
        assertNull(MDC.get(TraceIdFilter.TRACE_ID));
    }
}
