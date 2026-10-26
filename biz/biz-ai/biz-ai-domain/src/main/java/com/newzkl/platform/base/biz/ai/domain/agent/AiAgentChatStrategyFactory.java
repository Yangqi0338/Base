package com.newzkl.platform.base.biz.ai.domain.agent;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI Agent 对话策略工厂（按 {@link AiEnum.AgentType} 路由到对应策略实现）
 *
 * <p>Spring 注入全部策略实现自动建索引，新增 Agent 只需新增策略类，
 * 工厂核心代码无需改动（开闭原则）；未注册类型直接抛业务异常</p>
 *
 * @author KC
 */
@Component
public class AiAgentChatStrategyFactory {

    private final Map<AiEnum.AgentType, AiAgentChatStrategy> strategyMap;

    public AiAgentChatStrategyFactory(List<AiAgentChatStrategy> strategies) {
        this.strategyMap = strategies.stream()
                .collect(Collectors.toMap(AiAgentChatStrategy::agentType, Function.identity()));
    }

    /**
     * 按 Agent 类型取策略
     *
     * @param agentType Agent 类型
     * @return 该类型对应的策略
     * @throws BusinessException 类型未注册策略时抛出
     */
    public AiAgentChatStrategy getStrategy(AiEnum.AgentType agentType) {
        AiAgentChatStrategy strategy = strategyMap.get(agentType);
        ThrowsException.isTrue(strategy == null, BaseErrorCode.PARAM.getCode(), "不支持的 Agent 类型");
        return strategy;
    }
}
