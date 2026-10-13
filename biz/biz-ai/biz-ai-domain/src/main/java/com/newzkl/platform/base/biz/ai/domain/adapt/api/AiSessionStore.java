package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.session.AiSession;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

/**
 * AI 会话存储端口（会话的建立、查找、续期与并发占用）
 *
 * <p>会话只保留在服务端运行期内，不落库；服务重启后此前会话全部失效</p>
 *
 * @author Reach
 */
public interface AiSessionStore {

    /**
     * 按会话 ID 查找有效会话
     *
     * @param sessionId 会话 ID（可为 null，视为无会话）
     * @return 命中返回会话快照，未命中、已过期或不属于当前启动纪元返回 null
     */
    AiSession find(String sessionId);

    /**
     * 按账号、Agent 类型、端查找有效会话
     *
     * @param accountId 账号 ID
     * @param agentType Agent 类型
     * @param client    端（为 null 时按未知端处理）
     * @return 命中返回会话快照，未命中返回 null
     */
    AiSession findByKey(Long accountId, AiEnum.AgentType agentType, AccountEnum.Client client);

    /**
     * 新建会话（同一账号、Agent、端的旧会话被替换）
     *
     * @param accountId 账号 ID
     * @param agentType Agent 类型
     * @param client    端（为 null 时按未知端处理）
     * @return 新建的会话快照
     */
    AiSession create(Long accountId, AiEnum.AgentType agentType, AccountEnum.Client client);

    /**
     * 会话续期（刷新活跃时间并累加对话轮次）
     *
     * @param sessionId 会话 ID
     * @return 续期后的会话快照，未命中返回 null
     */
    AiSession touch(String sessionId);

    /**
     * 抢占会话的回答权
     *
     * @param sessionId 会话 ID
     * @return 抢占成功返回 true，会话不存在或已在回答中返回 false
     */
    boolean occupy(String sessionId);

    /**
     * 释放会话的回答权
     *
     * @param sessionId 会话 ID
     */
    void release(String sessionId);

    /**
     * 主动丢弃会话（会话关联的记忆等资源随之释放）
     *
     * @param sessionId 会话 ID（为空时忽略）
     */
    void invalidate(String sessionId);

    /**
     * 当前服务启动纪元（重启后变化，用于识别上一纪元的会话）
     */
    String bootEpoch();
}