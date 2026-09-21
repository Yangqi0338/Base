package com.newzkl.platform.base.common.core.ai.sse;

import cn.hutool.json.JSONUtil;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI SSE 流式发射器（平台封装，继承 SseEmitter）
 *
 * <p>直接继承 {@link SseEmitter}，Controller 可直接返回本类型（IS-A SseEmitter）。
 * 对外只暴露语义方法，内部统一 JSON 序列化（hutool JSONUtil）。</p>
 *
 * <h3>协议格式</h3>
 * <pre>
 * data: {"type":"session","sessionId":"会话ID"}      ← 会话分配（先于任何 delta 与 LLM 调用下发）
 * data: {"type":"delta","content":"增量文本"}       ← 流式增量
 * data: {"type":"markdown","content":"完整markdown"} ← 完整结果
 * data: {"type":"products","products":[{...}]}      ← 结构化商品卡片（选品检索轮）
 * data: {"type":"error","message":"错误描述"}        ← 错误
 * data: {"type":"done"}                              ← 结束
 * </pre>
 *
 * @author KC
 */
@Slf4j
public class AiSseEmitter extends SseEmitter {

    private static final long DEFAULT_TIMEOUT = 120_000L;
    // Java 21 虚拟线程：全局共享，每个 SSE 连接一个虚拟线程，零线程池开销
    private static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private final StringBuilder buffer = new StringBuilder();
    private volatile boolean done = false;

    public AiSseEmitter() {
        this(DEFAULT_TIMEOUT);
    }

    public AiSseEmitter(long timeoutMs) {
        super(timeoutMs);
        this.onTimeout(() -> {
            log.warn("AI SSE 超时");
            doComplete();
        });
        this.onError(e -> {
            log.error("AI SSE 错误", e);
            doComplete();
        });
    }

    /**
     * 发送会话 ID（首帧，必须先于任何增量下发）
     */
    public AiSseEmitter sendSession(String sessionId) {
        if (done || sessionId == null || sessionId.isEmpty()) return this;
        try {
            sendEvent(new SessionEvent(sessionId));
        } catch (IOException ignored) {}
        return this;
    }

    /**
     * 发送 markdown 流式增量（前端逐步渲染）
     */
    public AiSseEmitter sendDelta(String delta) throws IOException {
        if (done || delta == null || delta.isEmpty()) return this;
        buffer.append(delta);
        sendEvent(new DeltaEvent(delta));
        return this;
    }

    /**
     * 发送完整 markdown（前端可用于最终渲染/保存）
     */
    public AiSseEmitter sendMarkdown(String markdown) throws IOException {
        if (done) return this;
        sendEvent(new MarkdownEvent(markdown));
        return this;
    }

    /**
     * 发送结构化商品卡片列表（独立于 markdown 流，前端按卡片渲染）
     */
    public AiSseEmitter sendProducts(List<Map<String, Object>> products) throws IOException {
        if (done || products == null || products.isEmpty()) return this;
        sendEvent(new ProductsEvent(products));
        return this;
    }

    /**
     * 发送错误
     */
    public AiSseEmitter sendError(String message) throws IOException {
        if (done) return this;
        sendEvent(new ErrorEvent(message));
        return this;
    }

    /**
     * 发送完成信号并关闭连接
     */
    public AiSseEmitter sendDone() {
        if (done) return this;
        try {
            sendEvent(new DoneEvent());
        } catch (IOException ignored) {}
        doComplete();
        return this;
    }

    /**
     * 提交异步任务到虚拟线程（SSE 流式处理专用）
     */
    public void submit(Runnable task) {
        EXECUTOR.submit(task);
    }

    /**
     * 获取本次流式累积的完整 markdown
     */
    public String getAccumulated() {
        return buffer.toString();
    }

    // ==================== 内部 ====================

    private void sendEvent(Object event) throws IOException {
        String json = JSONUtil.toJsonStr(event);
        super.send(SseEmitter.event().data(json));
    }

    private void doComplete() {
        if (!done) {
            done = true;
            super.complete();
        }
    }

    // ==================== SSE 事件对象 ====================
    // 普通类 + getter（hutool JSONUtil 依赖 getter 序列化，record 无 getXxx 会序列化为空对象）

    /** 会话分配（首帧）
     */
    @Getter
    @RequiredArgsConstructor
    public static class SessionEvent {
        private final String type;
        private final String sessionId;

        public SessionEvent(String sessionId) {
            this("session", sessionId);
        }
    }

    /** 流式增量
     */
    @Getter
    @RequiredArgsConstructor
    public static class DeltaEvent {
        private final String type;
        private final String content;

        public DeltaEvent(String content) {
            this("delta", content);
        }
    }

    /** 完整 markdown
     */
    @Getter
    @RequiredArgsConstructor
    public static class MarkdownEvent {
        private final String type;
        private final String content;

        public MarkdownEvent(String content) {
            this("markdown", content);
        }
    }

    /** 结构化商品卡片列表
     */
    @Getter
    @RequiredArgsConstructor
    public static class ProductsEvent {
        private final String type;
        private final List<Map<String, Object>> products;

        public ProductsEvent(List<Map<String, Object>> products) {
            this("products", products);
        }
    }

    /** 错误
     */
    @Getter
    @RequiredArgsConstructor
    public static class ErrorEvent {
        private final String type;
        private final String message;

        public ErrorEvent(String message) {
            this("error", message);
        }
    }

    /** 完成
     */
    @Getter
    @RequiredArgsConstructor
    public static class DoneEvent {
        private final String type;

        public DoneEvent() {
            this("done");
        }
    }
}
