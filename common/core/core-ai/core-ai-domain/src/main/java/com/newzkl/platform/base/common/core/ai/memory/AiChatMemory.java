package com.newzkl.platform.base.common.core.ai.memory;

import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;

import java.util.List;

/**
 * AI 对话记忆端口（按会话保存多轮消息，供下一轮组装上下文）
 *
 * <p>只保存对话消息本身，窗口大小与单条长度裁剪由实现决定
 * <p>记忆只在进程运行期内有效，随会话失效或服务重启一并消失
 * <p>实现不得向上抛异常：读取失败按无历史处理，写入与清空失败只记日志
 *
 * @author KC
 */
public interface AiChatMemory {

    /**
     * 取某会话的历史消息（时间正序）
     *
     * @param sessionId 会话 ID（为空时返回空列表）
     * @return 已裁剪的历史消息，无历史时返回空列表而非 null
     */
    List<AiChatMessage> history(String sessionId);

    /**
     * 追加消息到某会话（中间件窗口裁剪与单条截断在此完成）
     *
     * @param sessionId 会话 ID（为空时忽略）
     * @param messages  待追加的消息（为空时忽略）
     */
    void append(String sessionId, List<AiChatMessage> messages);

    /**
     * 清空某会话的全部消息
     *
     * @param sessionId 会话 ID（为空时忽略）
     */
    void clear(String sessionId);
}