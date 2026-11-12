package com.newzkl.platform.base.biz.course.model.learning.res;

import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 最近学习内容出参
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningRecentRes extends BaseRes {

    /**
     * 内容ID
     */
    private Long courseId;

    /**
     * 内容标题
     */
    private String title;

    /**
     * 最近学习时间
     *
     * @ext 取最近一次章节观看时间
     */
    private LocalDateTime watchTime;
}
