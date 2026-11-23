package com.newzkl.platform.base.biz.course.model.learning.res;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 最近学习查询的仓储层中间载体
 *
 * <p>内容ID + 最近学习时间, 章节观看与详情访问两类记录聚合共用</p>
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
