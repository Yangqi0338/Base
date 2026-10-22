package com.newzkl.platform.base.common.ddd.action.config;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

/**
 * HTTP traceId 过滤器
 *
 * <p>优先复用请求头 {@code X-Request-Id}/{@code X-Trace-Id}, 否则生成 32 位无横线 UUID;
 * 写入 MDC 供日志 pattern 使用, 同时回写响应头 {@code X-Trace-Id}, 请求结束清理。</p>
 *
 * @author KC
 */
@Slf4j
public class TraceIdFilter implements Filter {

    /**
     * MDC 键与响应头
     */
    public static final String TRACE_ID = "traceId";
    public static final String TRACE_HEADER = "X-Trace-Id";
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    /**
     * 合法 traceId: 1-64 位字母/数字/点/下划线/中划线, 防止日志注入
     */
    private static final String VALID_TRACE_ID = "[A-Za-z0-9._-]{1,64}";

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String traceId = request.getHeader(REQUEST_ID_HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = request.getHeader(TRACE_HEADER);
        }
        if (traceId == null || !traceId.matches(VALID_TRACE_ID)) {
            traceId = UUID.randomUUID().toString().replace("-", "");
        }

        MDC.put(TRACE_ID, traceId);
        response.setHeader(TRACE_HEADER, traceId);
        try {
            filterChain.doFilter(servletRequest, servletResponse);
        } finally {
            MDC.remove(TRACE_ID);
        }
    }
}
