package com.newzkl.platform.base.biz.course.model.course.res;

import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.course.model.course.enums.LearningChannel;
import com.newzkl.platform.base.biz.course.model.course.vo.CourseExpandVO;
import com.newzkl.platform.base.common.core.model.annotation.JsonTranslate;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程出参
 *
 * <p>价格出参单位为元</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CourseRes extends BaseRes {

    /**
     * 课程编码
     */
    private String courseNo;

    /**
     * 课程标题
     */
    private String title;

    /**
     * 课程简介
     */
    private String intro;

    /**
     * 讲师ID
     */
    private Long lecturerId;

    /**
     * 课程分类ID
     */
    private Long categoryId;

    /**
     * 原价
     */
    private Money originalPrice;

    /**
     * 售价
     */
    private Money sellPrice;

    /**
     * 虚拟购买次数
     */
    private Integer virtualPurchaseCount;

    /**
     * 实际购买数量
     */
    private Integer purchaseCount;

    /**
     * 封面图URL
     */
    private String coverImage;

    /**
     * 轮播图URL, 多个用逗号分隔
     */
    private String carouselImages;

    /**
     * 视频介绍URL
     */
    private String videoUrl;

    /**
     * 课程详情富文本
     */
    private String details;

    /**
     * 有效章节数量, 启用且未删除
     */
    private Integer chapterCount;

    /**
     * 累计时长, 单位百分秒
     */
    private Long totalDurationCentisecond;

    /**
     * 累计时长, 单位秒, 冗余便于前端使用
     */
    private Double totalDurationSeconds;

    /**
     * 是否已付费: 是 / 否, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo isPay = CommonEnum.YesOrNo.NO;

    /**
     * 是否启用: 1-启用, 0-禁用
     */
    @JsonTranslate(index = 1)
    private CommonEnum.YesOrNo isEnabled;

    @JsonUnwrapped
    private CourseExpandVO expand;

    /**
     * 分类名称, 兼容历史单分类字段, 取 {@link #expand} 分类名称集合的首个
     *
     * @ext 只出不进, 仅序列化输出, 新端请使用平铺的 categoryNames
     */
    public String getCategoryName() {
        return expand == null ? null : CollUtil.getFirst(expand.getCategoryNames());
    }

    /**
     * 最新标记
     *
     * @ext 仅平台学习内容回显, 发布时间近 7 天为 true
     */
    private Boolean latestFlag;

    /**
     * 排序值
     *
     * @ext 仅平台学习内容回显, 0-999 越大越靠前
     */
    private Integer sortValue;

    /**
     * 可见渠道集合
     *
     * @ext 仅平台学习内容回显, 由枚举名逗号串拆分
     */
    private List<LearningChannel> channels;

    /**
     * 发布时间
     *
     * @ext 仅平台学习内容回显
     */
    private LocalDateTime publishTime;
}
