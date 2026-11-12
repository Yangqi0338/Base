package com.newzkl.platform.base.biz.course.model.course.res;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 课程 C 端列表出参
 *
 * <p>供
 * {@code /appCourse/page}、{@code /appCourse/get/{id}} 使用。相对 {@code CourseRes}
 * 多出 {@code watchCount}(当前用户已观看章节数)与讲师头像/讲师分类名称(详情时回填),
 * 其余字段一致, 故直接继承 {@code CourseRes} 复用。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppCourseRes extends CourseRes {

    /**
     * 当前用户已观看章节的数量
     */
    private Integer watchCount;

    /**
     * 讲师头像URL
     */
    private String lecturerAvatarUrl;

    /**
     * 讲师分类名称
     */
    private String lecturerCategoryName;
}
