package com.newzkl.platform.base.biz.course.model.course.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 课程分页查询
 *
 * <p>迁移自 {@code com.zkl.scm.user.domain.course.model.req.CoursePageReq}
 * (源直接继承 mybatis-plus {@code Page}, 新架构统一继承 {@code BizPageQuery})。
 * 管理端 {@code /course/page} 与 C 端 {@code /appCourse/page} 共用本查询对象, 与旧实现一致。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseQuery extends BizPageQuery {

    /**
     * 课程标题, 模糊查询
     */
    private String title;

    /**
     * 课程编码, 精确查询
     *
     * <p>课程编码唯一, 按编码取单条时使用; 为空不参与查询。</p>
     */
    private String courseNo;

    /**
     * 课程分类ID
     */
    private Long categoryId;

    /**
     * 讲师ID
     */
    private Long lecturerId;

    /**
     * 讲师ID集合, 精确查询
     *
     * <p>供讲师跨表条件(如金牌标识)先查出讲师主键集合后回滤课程使用:
     * {@code null} 表示不过滤; 空集合表示无命中讲师, 生成主键 {@code -1} 的恒空条件。</p>
     */
    private List<Long> lecturerIds;

    /**
     * 是否启用
     *
     * @ext 1-启用, 0-禁用; 为空查全部
     */
    private Integer isEnabled;

    /**
     * 是否金牌(讲师)
     *
     * @ext 1-金牌, 0-非金牌; 为空查全部
     */
    private Integer isTop;
}
