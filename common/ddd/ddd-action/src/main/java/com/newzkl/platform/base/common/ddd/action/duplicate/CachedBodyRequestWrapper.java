package com.newzkl.platform.base.common.ddd.action.duplicate;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 请求体缓存包装器
 *
 * <p>servlet 请求体流只能读一次, 此处构造时全量读入内存缓存, 后续 {@code getInputStream} /
 * {@code getReader} 均从缓存重建, 使前置环节 (openapi 签名校验 / 重复提交拦截器算报文散列)
 * 与 {@code @RequestBody} 绑定都能读到报文。全局唯一实现, 各过滤器共用,
 * 已包装过的请求勿重复包装 (判 {@code instanceof} 跳过)</p>
 *
 * @author KC
 */
public class CachedBodyRequestWrapper extends HttpServletRequestWrapper {

    /**
     * 缓存的请求体
     */
    private final byte[] cachedBody;

    public CachedBodyRequestWrapper(HttpServletRequest request) throws IOException {
        super(request);
        this.cachedBody = request.getInputStream().readAllBytes();
    }

    /**
     * 取缓存的请求体原文
     *
     * @return 请求体字节
     */
    public byte[] getCachedBody() {
        return cachedBody;
    }

    @Override
    public ServletInputStream getInputStream() {
        ByteArrayInputStream delegate = new ByteArrayInputStream(cachedBody);
        return new ServletInputStream() {
            @Override
            public boolean isFinished() {
                return delegate.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener readListener) {
                throw new UnsupportedOperationException();
            }

            @Override
            public int read() {
                return delegate.read();
            }

            @Override
            public int read(byte[] b, int off, int len) {
                return delegate.read(b, off, len);
            }
        };
    }

    @Override
    public BufferedReader getReader() {
        Charset charset = getCharacterEncoding() == null
                ? StandardCharsets.UTF_8 : Charset.forName(getCharacterEncoding());
        return new BufferedReader(new InputStreamReader(getInputStream(), charset));
    }
}
