package com.newzkl.platform.base.biz.course.model.chapter.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 课程章节分页查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseChapterQuery extends BizPageQuery {

    /**
     * 所属课程ID, 查某课程下的章节
     */
    private Long courseId;

    /**
     * 章节标题, 模糊查询
     */
    private String title;

    /**
     * 章节数, 精确查询
     *
     * <p>用于同一课程下章节序号的唯一性校验, 为空不参与查询。</p>
     */
    private Integer chapterNum;

    /**
     * 排除的章节主键
     *
     * <p>唯一性校验时排除自身, 为空不排除。</p>
     */
    private Long notId;

    /**
     * 是否免费
     *
     * @ext 1-免费, 0-付费; 为空查全部
     */
    private CommonEnum.YesOrNo isFree;

    /**
     * 是否启用
     *
     * @ext 1-启用, 0-禁用; 为空查全部
     */
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "course_id,chapter_num", "ASC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
