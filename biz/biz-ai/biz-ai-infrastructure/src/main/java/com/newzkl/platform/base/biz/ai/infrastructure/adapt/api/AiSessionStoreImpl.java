package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiSessionStore;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.session.AiSession;
import com.newzkl.platform.base.common.core.ai.memory.AiChatMemory;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

/**
 * AI 会话存储实现（会话只存在于进程运行期）
 *
 * <p>按 sessionId 主存、按账号+Agent+端建二级索引，两者使用同一淘汰与过期口径
 * <p>服务启动时确定一个启动纪元并写入会话 ID，重启后旧 ID 因纪元不符直接判为失效
 * <p>回答并发以会话持有对象内的标记实现，超过流式超时仍未释放视为可抢占
 * <p>会话被淘汰或主动丢弃时同步释放其对话记忆，避免记忆残留
 *
 * @author Reach
 */
@Slf4j
@Component
public class AiSessionStoreImpl implements AiSessionStore {

    /**
     * 会话总量上限（超出按最久未访问淘汰）
     */
    private static final long MAX_SESSIONS = 100_000L;

    /**
     * 会话空闲过期时长（分钟）
     */
    private static final long TTL_MINUTES = 30L;

    /**
     * 回答占用超时时长（毫秒），与 SSE 默认超时对齐
     */
    private static final long ANSWER_TIMEOUT_MS = 120_000L;

    private static final String ID_PREFIX = "ai-";
    private static final String ID_SEPARATOR = "-";
    private static final String KEY_SEPARATOR = ":";
    private static final String UNKNOWN_CLIENT = "UNKNOWN";

    /**
     * 启动纪元（实例构造时确定，重启后变化）
     */
    private final String bootEpoch = String.valueOf(System.currentTimeMillis());

    /**
     * 会话 ID 序号（同一纪元内自增）
     */
    private final AtomicLong sequence = new AtomicLong();

    /**
     * 会话主存：sessionId → 会话持有对象
     */
    private final Cache<String, SessionHolder> sessionCache;

    /**
     * 复合键索引：账号+Agent+端 → sessionId
     */
    private final Cache<String, String> keyIndexCache;

    /**
     * 对话记忆（会话淘汰或丢弃时同步释放）
     */
    private final AiChatMemory chatMemory;

    public AiSessionStoreImpl(AiChatMemory chatMemory) {
        this.chatMemory = chatMemory;

        this.sessionCache = Caffeine.newBuilder()
                .maximumSize(MAX_SESSIONS)
                .expireAfterAccess(Duration.ofMinutes(TTL_MINUTES))
                .removalListener((Object key, Object value, RemovalCause cause) -> {
                    log.debug("会话移除: sessionId={}, cause={}", key, cause);
                    clearMemory((String) key);
                })
                .build();

        this.keyIndexCache = Caffeine.newBuilder()
                .maximumSize(MAX_SESSIONS)
                .expireAfterAccess(Duration.ofMinutes(TTL_MINUTES))
                .build();
    }

    @Override
    public AiSession find(String sessionId) {
        SessionHolder holder = findHolder(sessionId);
        return holder == null ? null : holder.snapshot(sessionId, bootEpoch);
    }

    @Override
    public AiSession findByKey(Long accountId, AiEnum.AgentType agentType, AccountEnum.Client client) {
        String sessionId = keyIndexCache.getIfPresent(key(accountId, agentType, client));
        return sessionId == null ? null : find(sessionId);
    }

    @Override
    public AiSession create(Long accountId, AiEnum.AgentType agentType, AccountEnum.Client client) {
        String sessionId = ID_PREFIX + bootEpoch + ID_SEPARATOR + sequence.incrementAndGet();
        SessionHolder holder = new SessionHolder(accountId, agentType, client);
        sessionCache.put(sessionId, holder);
        keyIndexCache.put(key(accountId, agentType, client), sessionId);
        log.debug("会话新建: sessionId={}, accountId={}, agentType={}", sessionId, accountId, agentType);
        return holder.snapshot(sessionId, bootEpoch);
    }

    @Override
    public AiSession touch(String sessionId) {
        SessionHolder holder = findHolder(sessionId);
        if (holder == null) {
            return null;
        }
        holder.touch();
        return holder.snapshot(sessionId, bootEpoch);
    }

    @Override
    public boolean occupy(String sessionId) {
        SessionHolder holder = findHolder(sessionId);
        return holder != null && holder.occupy(ANSWER_TIMEOUT_MS);
    }

    @Override
    public void release(String sessionId) {
        SessionHolder holder = findHolder(sessionId);
        if (holder != null) {
            holder.release();
        }
    }

    @Override
    public void invalidate(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        // 主动失效会触发移除回调，记忆在回调里统一释放
        sessionCache.invalidate(sessionId);
    }

    @Override
    public String bootEpoch() {
        return bootEpoch;
    }

    // ==================== 内部 ====================

    /**
     * 释放会话对应的对话记忆（失败不影响缓存维护线程）
     */
    private void clearMemory(String sessionId) {
        try {
            chatMemory.clear(sessionId);
        } catch (Exception e) {
            log.warn("会话记忆清理失败: sessionId={}, {}", sessionId, e.getMessage());
        }
    }

    /**
     * 取会话持有对象（含纪元校验）
     */
    private SessionHolder findHolder(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return null;
        }
        if (!bootEpoch.equals(parseEpoch(sessionId))) {
            return null;
        }
        return sessionCache.getIfPresent(sessionId);
    }

    /**
     * 从会话 ID 解析启动纪元（非本实现的 ID 格式返回 null）
     */
    private String parseEpoch(String sessionId) {
        if (!sessionId.startsWith(ID_PREFIX)) {
            return null;
        }
        int start = ID_PREFIX.length();
        int end = sessionId.indexOf(ID_SEPARATOR, start);
        return end > start ? sessionId.substring(start, end) : null;
    }

    /**
     * 复合键（账号+Agent+端）
     */
    private String key(Long accountId, AiEnum.AgentType agentType, AccountEnum.Client client) {
        return accountId + KEY_SEPARATOR + agentType.name() + KEY_SEPARATOR
                + (client != null ? client.name() : UNKNOWN_CLIENT);
    }

    /**
     * 会话持有对象（保存会话元数据与回答占用标记）
     */
    private static final class SessionHolder {

        private final Long accountId;
        private final AiEnum.AgentType agentType;
        private final AccountEnum.Client client;
        private final LocalDateTime createdAt;

        private volatile LocalDateTime lastActiveAt;
        private volatile int turns;
        private volatile boolean answering;
        private volatile long answerStartAt;

        SessionHolder(Long accountId, AiEnum.AgentType agentType, AccountEnum.Client client) {
            this.accountId = accountId;
            this.agentType = agentType;
            this.client = client;
            this.createdAt = LocalDateTime.now();
            this.lastActiveAt = this.createdAt;
        }

        /**
         * 续期并累加轮次
         */
        synchronized void touch() {
            this.turns++;
            this.lastActiveAt = LocalDateTime.now();
        }

        /**
         * 抢占回答权（上一轮超过超时未释放则视为可抢占）
         */
        synchronized boolean occupy(long timeoutMs) {
            long now = System.currentTimeMillis();
            if (answering && now - answerStartAt <= timeoutMs) {
                return false;
            }
            this.answering = true;
            this.answerStartAt = now;
            return true;
        }

        synchronized void release() {
            this.answering = false;
        }

        AiSession snapshot(String sessionId, String bootEpoch) {
            return new AiSession(sessionId, accountId, agentType, client,
                    createdAt, lastActiveAt, turns, bootEpoch);
        }
    }
}