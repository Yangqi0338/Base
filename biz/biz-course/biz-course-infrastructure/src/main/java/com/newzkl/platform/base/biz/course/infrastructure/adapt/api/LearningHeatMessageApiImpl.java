package com.newzkl.platform.base.biz.course.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.course.domain.adapt.api.LearningHeatEventApi;
import com.newzkl.platform.base.biz.course.model.learning.event.LearningContentVisitEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 学习内容热度事件出站端口实现
 *
 * <p>埋点事件经 MQ 投递, 发送失败由调用方兜底(丢弃当次 UV 计分不阻断访问)</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LearningHeatMessageApiImpl implements LearningHeatEventApi {

    @Override
    public void publishContentVisit(Long courseId, Long accountId) {
        LearningContentVisitEvent event = new LearningContentVisitEvent();
        event.setCourseId(courseId);
        event.setAccountId(accountId);
        event.setVisitTime(LocalDateTime.now());
        MQUtil.send(MQ.Tag.LEARNING_CONTENT_VISIT_EVENT, event);
    }
}
