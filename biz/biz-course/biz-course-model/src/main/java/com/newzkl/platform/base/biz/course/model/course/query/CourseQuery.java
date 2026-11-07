package com.newzkl.platform.base.biz.course.model.course.query;

import com.newzkl.platform.base.biz.course.model.course.enums.LearningChannel;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 课程分页查询
 *
 * <p>管理端 {@code /course/page} 与 C 端 {@code /appCourse/page} 共用本查询对象。</p>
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
     */
    private String courseNo;

    /**
     * 课程分类ID
     */
    private Long categoryId;

    /**
     * 讲师ID集合, 精确查询
     */
    private List<Long> lecturerIds;
    public void setLecturerId(Long lecturerId){
        this.lecturerIds = doWrapperList(this.lecturerIds, lecturerId);
    }

    /**
     * 是否启用
     */
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 是否金牌
     */
    private CommonEnum.YesOrNo isTop;

    /**
     * 分类ID集合
     *
     * @ext 仅平台学习内容使用, 多选 FIND_IN_SET OR 过滤; 课程侧不填行为不变
     */
    private List<Long> categoryIds;

    /**
     * 可见渠道集合
     *
     * @ext 仅平台学习内容使用, FIND_IN_SET OR 过滤; 课程侧不填行为不变
     */
    private List<LearningChannel> channels;

    /**
     * 身份口径
     *
     * @ext 为空按 CHANNEL(课程), PLATFORM 为学习中心内容
     */
    private AccountEnum.Identity identity;
}
