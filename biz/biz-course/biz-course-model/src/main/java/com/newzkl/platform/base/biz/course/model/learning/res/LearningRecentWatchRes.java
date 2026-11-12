package com.newzkl.platform.base.biz.course.model.learning.res;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 最近章节观看统计出参
 *
 * <p>最近学习查询的仓储层中间载体, 按内容聚合的最近一次观看时间</p>
 *
 * @author noah
 */
@Data
public class LearningRecentWatchRes {

    /**
     * 内容ID
     */
    private Long courseId;

    /**
     * 最近观看时间
     */
    private LocalDateTime watchTime;
}
