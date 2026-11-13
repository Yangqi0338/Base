package com.newzkl.platform.base.biz.course.model.chapter.res;

import cn.hutool.core.lang.Opt;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.course.model.watch.res.CourseChapterWatchRecordRes;
import com.newzkl.platform.base.common.core.model.annotation.JsonTranslate;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 课程章节出参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseChapterRes extends BaseRes {

    /**
     * 所属课程ID
     */
    private Long courseId;

    /**
     * 所属课程名称, 冗余展示
     */
    private String courseName;

    /**
     * 章节标题
     */
    private String title;

    /**
     * 章节数
     */
    private Integer chapterNum;

    /**
     * 虚拟学习人数
     */
    private Integer virtualStudyCount;

    /**
     * 是否免费: 1-是, 0-否
     */
    private CommonEnum.YesOrNo isFree;

    public String getIsFreeDesc(){
        return isFree == CommonEnum.YesOrNo.YES ? "免费" : "付费";
    }

    /**
     * 自媒体上传视频URL
     */
    private String selfMediaUrl;

    /**
     * 外部自媒体链接
     */
    private String externalMediaUrl;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 视频时长, 单位秒
     */
    private Double durationCentisecond;

    /**
     * 视频时长描述
     */
    private String durationDesc;

    /**
     * 是否启用
     */
    @JsonTranslate(index = 1)
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 当前用户观看记录, 仅 C 端详情查询时回填; 管理端或未登录为 null
     */
    private CourseChapterWatchRecordRes watchRecord;
}
