package com.newzkl.platform.base.biz.ai.model.agent;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI Agent 对话请求（domain 入参）
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiAgentChatReq {

    /**
     * Agent 类型
     */
    private AiEnum.AgentType agentType;

    /**
     * 用户消息
     */
    private String message;

    /**
     * 会话 ID
     * @ext 服务端解析后的权威会话, 用于占用与计量关联
     */
    private String sessionId;

    /**
     * 当前账号 ID
     */
    private Long accountId;

    /**
     * 当前身份枚举
     */
    private AccountEnum.Identity identity;

    /**
     * 当前端枚举
     */
    private AccountEnum.Client client;
}
