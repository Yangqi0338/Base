package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiGenerateEventApi;
import com.newzkl.platform.base.biz.ai.model.event.AiGenerateEvent;
import com.newzkl.platform.base.biz.ai.model.event.AiTaskFinishEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@link AiGenerateEventApi} 的基础设施实现
 *
 * <p>经 {@code MQUtil} 把任务创建事件投到对应 tag, 负载为事件本体不带包装字段;
 * 投递失败不向上抛, 不影响生图/生视频主流程</p>
 */
@Slf4j
@Component
public class AiGenerateEventApiImpl implements AiGenerateEventApi {

    @Override
    public void publish(AiGenerateEvent event) {
        MQUtil.send(MQ.Tag.AI_GENERATE_EVENT, event);
        log.info("AI 生成任务事件已投递 tag={} bizType={} taskNo={}",
                MQ.Tag.AI_GENERATE_EVENT, event.getBizType(), event.getTaskNo());
    }

    @Override
    public void publishFinish(AiTaskFinishEvent event) {
        MQUtil.send(MQ.Tag.AI_TASK_FINISH_EVENT, event);
        log.info("AI 任务完成事件已投递 tag={} scene={} taskNo={}",
                MQ.Tag.AI_TASK_FINISH_EVENT, event.getScene(), event.getTaskNo());
    }
}
