package com.newzkl.platform.base.biz.course.model.learning.event;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学习内容访问埋点事件
 *
 * <p>UV 计分埋点在 {@code visibleContentDetail} 投递, 消费端按账号/统计日去重后累加热度指数;
 * visitTime 为事件访问时间, 迟到消息的统计日口径以它为准</p>
 *
 * @author noah
 */
@Data
public class LearningContentVisitEvent implements Serializable {

    /**
     * 学习内容主键
     */
    @NotNull
    private Long courseId;

    /**
     * 访问人账号ID
     */
    @NotNull
    private Long accountId;

    /**
     * 访问时间
     */
    private LocalDateTime visitTime;
}
