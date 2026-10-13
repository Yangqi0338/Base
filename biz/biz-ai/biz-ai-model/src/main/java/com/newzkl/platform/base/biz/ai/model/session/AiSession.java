package com.newzkl.platform.base.biz.ai.model.session;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * AI 会话快照（会话当前状态的一次只读快照）
 *
 * <p>会话由账号、Agent 类型、端三者共同确定，同一组合在服务端只保留一个活跃会话</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiSession {

    /**
     * 会话 ID
     */
    private String sessionId;

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * Agent 类型
     */
    private AiEnum.AgentType agentType;

    /**
     * 端
     */
    private AccountEnum.Client client;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 最近活跃时间
     * @ext 每轮对话刷新
     */
    private LocalDateTime lastActiveAt;

    /**
     * 已进行的对话轮次
     */
    private int turns;

    /**
     * 所属服务启动纪元
     * @ext 重启后变化, 用于识别失效会话
     */
    private String bootEpoch;
}
