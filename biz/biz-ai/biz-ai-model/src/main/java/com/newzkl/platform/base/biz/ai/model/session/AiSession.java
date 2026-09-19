package com.newzkl.platform.base.biz.ai.model.session;

import com.newzkl.platform.base.biz.ai.model.enums.AiAgentType;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.time.LocalDateTime;

/**
 * AI 会话快照（会话当前状态的一次只读快照）
 *
 * <p>会话由账号、Agent 类型、端三者共同确定，同一组合在服务端只保留一个活跃会话</p>
 *
 * @param sessionId    会话 ID
 * @param accountId    账号 ID
 * @param agentType    Agent 类型
 * @param client       端
 * @param createdAt    创建时间
 * @param lastActiveAt 最近活跃时间（每轮对话刷新）
 * @param turns        已进行的对话轮次
 * @param bootEpoch    所属服务启动纪元（重启后变化，用于识别失效会话）
 * @author Reach
 */
public record AiSession(
        String sessionId,
        Long accountId,
        AiAgentType agentType,
        AccountEnum.Client client,
        LocalDateTime createdAt,
        LocalDateTime lastActiveAt,
        int turns,
        String bootEpoch
) {
}