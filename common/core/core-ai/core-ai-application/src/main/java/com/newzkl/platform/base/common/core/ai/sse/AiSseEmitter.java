package com.newzkl.platform.base.common.core.ai.sse;

import cn.hutool.json.JSONUtil;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;
import reactor.core.Disposables;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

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
 * data: {"type":"thinking","content":"思考片段"}    ← 思考内容增量（仅行业分析报告链路）
 * data: {"type":"markdown","content":"完整markdown"} ← 完整结果
 * data: {"type":"products","products":[{...}]}      ← 结构化商品卡片（选品检索轮）
 * data: {"type":"image","url":"...","width":1024,"height":1024,"alt":"..."} ← 图片设计结果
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
    private final AtomicBoolean done = new AtomicBoolean();
    private final Disposable.Swap subscription = Disposables.swap();
    private final AtomicReference<ScheduledExecutorService> heartbeat = new AtomicReference<>();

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
        this.onCompletion(this::doComplete);
    }

    /**
     * 关联本次回答的生成任务
     *
     * <p>连接关闭时取消任务，若连接已关闭则立即取消，避免注册与断连的竞态</p>
     *
     * @param subscription 可取消的回答订阅
     */
    public void bindSubscription(Disposable subscription) {
        this.subscription.update(subscription);
    }

    /**
     * 发送会话 ID（首帧，必须先于任何增量下发）
     */
    public AiSseEmitter sendSession(String sessionId) {
        if (done.get() || sessionId == null || sessionId.isEmpty()) return this;
        try {
            sendEvent(new SessionEvent(sessionId));
        } catch (IOException ignored) {}
        return this;
    }

    /**
     * 发送 markdown 流式增量（前端逐步渲染）
     */
    public AiSseEmitter sendDelta(String delta) throws IOException {
        if (done.get() || delta == null || delta.isEmpty()) return this;
        buffer.append(delta);
        sendEvent(new DeltaEvent(delta));
        return this;
    }

    /**
     * 发送思考内容增量（与正文分离，不进入最终 markdown）
     */
    public AiSseEmitter sendThinking(String thinking) throws IOException {
        if (done.get() || thinking == null || thinking.isEmpty()) return this;
        sendEvent(new ThinkingEvent(thinking));
        return this;
    }

    /**
     * 发送完整 markdown（前端可用于最终渲染/保存）
     */
    public AiSseEmitter sendMarkdown(String markdown) throws IOException {
        if (done.get()) return this;
        sendEvent(new MarkdownEvent(markdown));
        return this;
    }

    /**
     * 发送结构化商品卡片列表（独立于 markdown 流，前端按卡片渲染）
     */
    public AiSseEmitter sendProducts(List<Map<String, Object>> products) throws IOException {
        if (done.get() || products == null || products.isEmpty()) return this;
        sendEvent(new ProductsEvent(products));
        return this;
    }

    /**
     * 发送图片结果（图片地址由业务层转存后的平台地址）
     *
     * @param url    平台图片地址
     * @param width  图片宽度，未知为空
     * @param height 图片高度，未知为空
     * @param alt    替代文本
     */
    public AiSseEmitter sendImage(String url, Integer width, Integer height, String alt) throws IOException {
        if (done.get() || url == null || url.isEmpty()) return this;
        sendEvent(new ImageEvent(url, width, height, alt));
        return this;
    }

    /**
     * 启动心跳（等待生图期间保持连接）
     *
     * @param intervalMs 心跳间隔（毫秒），小于等于 0 时不启动
     */
    public AiSseEmitter startHeartbeat(long intervalMs) {
        if (intervalMs <= 0 || done.get()) {
            return this;
        }
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ai-sse-heartbeat");
            thread.setDaemon(true);
            return thread;
        });
        if (!heartbeat.compareAndSet(null, scheduler)) {
            scheduler.shutdownNow();
            return this;
        }
        scheduler.scheduleAtFixedRate(() -> {
            if (done.get()) {
                stopHeartbeat();
                return;
            }
            try {
                sendHeartbeat();
            } catch (Exception e) {
                log.debug("AI SSE 心跳发送失败，连接可能已断开");
                stopHeartbeat();
                doComplete();
            }
        }, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
        return this;
    }

    /**
     * 发送错误
     */
    public AiSseEmitter sendError(String message) throws IOException {
        if (done.get()) return this;
        sendEvent(new ErrorEvent(message));
        return this;
    }

    /**
     * 发送完成信号并关闭连接
     */
    public AiSseEmitter sendDone() {
        if (done.compareAndSet(false, true)) {
            try {
                sendEvent(new DoneEvent());
            } catch (IOException ignored) {
            } finally {
                closeSubscription();
            }
        }
        return this;
    }

    /**
     * 提交异步任务（SSE 流式处理专用）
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

    protected void sendEvent(Object event) throws IOException {
        String json = JSONUtil.toJsonStr(event);
        super.send(SseEmitter.event().data(json));
    }

    /**
     * 发送心跳注释帧
     *
     * <p>注释帧不携带 data, 不改变既有事件类型语义</p>
     */
    protected void sendHeartbeat() throws IOException {
        super.send(SseEmitter.event().comment("ping"));
    }

    private void doComplete() {
        if (done.compareAndSet(false, true)) {
            stopHeartbeat();
            closeSubscription();
        }
    }

    private void stopHeartbeat() {
        ScheduledExecutorService scheduler = heartbeat.getAndSet(null);
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    private void closeSubscription() {
        try {
            subscription.dispose();
        } finally {
            stopHeartbeat();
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

    /** 思考内容增量
     */
    @Getter
    @RequiredArgsConstructor
    public static class ThinkingEvent {
        private final String type;
        private final String content;

        public ThinkingEvent(String content) {
            this("thinking", content);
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

    /** 图片结果
     */
    @Getter
    @RequiredArgsConstructor
    public static class ImageEvent {
        private final String type;
        private final String url;
        private final Integer width;
        private final Integer height;
        private final String alt;

        public ImageEvent(String url, Integer width, Integer height, String alt) {
            this("image", url, width, height, alt);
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
