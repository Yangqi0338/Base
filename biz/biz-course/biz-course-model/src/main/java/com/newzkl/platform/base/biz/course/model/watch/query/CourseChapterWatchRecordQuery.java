package com.newzkl.platform.base.biz.course.model.watch.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 课程章节观看记录分页查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseChapterWatchRecordQuery extends BizPageQuery {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 章节ID
     */
    private Long courseChapterId;

    /**
     * 是否观看过
     *
     * @ext 1-是, 0-否
     */
    private Integer isWatched;
}
