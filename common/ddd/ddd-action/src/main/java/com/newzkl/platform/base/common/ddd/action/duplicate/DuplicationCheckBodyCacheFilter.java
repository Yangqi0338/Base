package com.newzkl.platform.base.common.ddd.action.duplicate;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * 请求体缓存过滤器
 *
 * <p>为 {@link DuplicationCheckInterceptor} 的报文散列铺路: 写请求提前包成
 * {@link CachedBodyRequestWrapper}, 报文全量入内存供前置散列与下游绑定共用。
 * 两道防线控内存: multipart 文件上传不包; contentLength 超过 {@link #MAX_CACHE_BYTES}
 * 不包 (拦截器退化为 URI + queryString key)。已被其他过滤器包装过的请求不重复包装</p>
 *
 * @author KC
 */
@Component
public class DuplicationCheckBodyCacheFilter extends OncePerRequestFilter implements Ordered {

    /**
     * 缓存上限 2MB, 超出不包 (防大报文/上传撑爆内存)
     */
    private static final long MAX_CACHE_BYTES = 2L * 1024 * 1024;
    /**
     * 仅写方法需要报文散列
     */
    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");

    @Override
    public int getOrder() {
        // 靠前者列, 保证 DispatcherServlet 前包装到位即可, 与鉴权过滤器谁先谁后无涉
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (request instanceof CachedBodyRequestWrapper) {
            return true;
        }
        if (!WRITE_METHODS.contains(request.getMethod())) {
            return true;
        }
        String contentType = request.getContentType();
        if (contentType != null && contentType.startsWith("multipart/")) {
            return true;
        }
        long contentLength = request.getContentLengthLong();
        return contentLength <= 0 || contentLength > MAX_CACHE_BYTES;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        filterChain.doFilter(new CachedBodyRequestWrapper(request), response);
    }
}
