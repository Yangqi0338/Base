package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.event.AiGenerateEvent;
import com.newzkl.platform.base.biz.ai.model.event.AiTaskFinishEvent;

/**
 * AI 生成任务事件投递端口
 *
 * <p>领域侧只表达"一次生图/生视频任务已创建"与"一次 AI 任务已生成成功",
 * 具体消息通道由基础设施实现</p>
 */
public interface AiGenerateEventApi {

    /**
     * 投递一条 AI 生成任务事件
     *
     * @param event 事件负载
     */
    void publish(AiGenerateEvent event);

    /**
     * 投递一条 AI 任务完成事件
     *
     * @param event 完成事件负载, 成功时点单发, 失败不投递
     */
    void publishFinish(AiTaskFinishEvent event);
}
