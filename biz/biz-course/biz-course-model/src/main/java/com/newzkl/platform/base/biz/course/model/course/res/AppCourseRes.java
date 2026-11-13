package com.newzkl.platform.base.biz.course.model.course.res;

import com.newzkl.platform.base.biz.course.model.chapter.res.CourseChapterRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 课程 C 端列表出参
 *
 * <p>供
 * {@code /appCourse/page}、{@code /appCourse/get/{id}} 使用。相对 {@code CourseRes}
 * 多出 {@code watchCount}(当前用户已观看章节数)与讲师头像/讲师分类名称(详情时回填),
 * {@code chapterList} 仅详情查询({@code get/{id}}、{@code getByNo})时回填,
 * 列表分页不填以避免 N+1 查询。
 * {@code isFree} 由 {@code chapterList} 实时推导，不落字段。</p>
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

    /**
     * 章节列表, 按章节数升序; 仅详情查询时填充, 列表分页为 null
     */
    private List<CourseChapterRes> chapterList;

    /**
     * 课程是否免费: 所有章节均免费则为 {@link CommonEnum.YesOrNo#YES},
     * 任意章节付费则为 {@link CommonEnum.YesOrNo#NO};
     * 章节列表为空或未填充时视为免费。由 {@code chapterList} 实时计算，不落字段。
     */
    public CommonEnum.YesOrNo getIsFree() {
        if (chapterList == null || chapterList.isEmpty()) {
            return CommonEnum.YesOrNo.YES;
        }
        boolean allFree = chapterList.stream()
                .allMatch(item -> CommonEnum.YesOrNo.YES == item.getIsFree());
        return allFree ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO;
    }
}
