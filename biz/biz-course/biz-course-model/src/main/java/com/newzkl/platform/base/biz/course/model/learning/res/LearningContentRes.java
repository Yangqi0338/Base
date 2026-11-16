package com.newzkl.platform.base.biz.course.model.learning.res;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.course.model.course.enums.LearningChannel;
import com.newzkl.platform.base.biz.course.model.course.vo.CourseExpandVO;
import com.newzkl.platform.base.common.core.model.annotation.JsonTranslate;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 学习内容出参
 *
 * <p>{@code id}/{@code createTime}/{@code updateTime} 继承自 {@code BaseRes}。</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningContentRes extends BaseRes {

    /**
     * 内容编号
     */
    private String contentNo;

    /**
     * 内容标题
     */
    private String title;

    /**
     * 内容摘要
     */
    private String summary;

    /**
     * 封面图URL
     */
    private String coverImage;

    /**
     * 正文内容
     *
     * <p>富文本</p>
     */
    private String details;

    /**
     * 内容分类ID集合
     */
    private List<Long> categoryIds;

    /**
     * 发布人ID
     */
    private Long publisherId;

    /**
     * 发布渠道集合
     */
    private List<LearningChannel> channels;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 排序值
     *
     * @ext 1-999, 未填为 0, 数值越大排序越靠前
     */
    private Integer sortValue;

    /**
     * 上下架状态
     *
     * @ext 1-已上架, 0-已下架
     */
    @JsonTranslate(index = 1)
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 热度指数
     *
     * <p>运营展示指数, 不代表真实浏览量或学习人数; 0 为未初始化哨兵, 存量内容保持 0</p>
     *
     * @ext 上架时随机初始化 120~400, 前 7 天每日自增 50~200, 第 8~30 天每日自增 10~100, 满 30 天停止
     */
    private Long hotValue;

    /**
     * 最新标记
     *
     * @ext 发布时间近 7 天为 true
     */
    private Boolean latestFlag;

    /**
     * 当前登录账号是否已收藏
     *
     * @ext 仅内容详情端点回填, 其余端点为 null
     */
    private Boolean isCollected;

    /**
     * 收藏时间
     *
     * @ext 仅收藏列表端点回填, 其余端点为 null
     */
    private LocalDateTime collectTime;

    @JsonUnwrapped
    private CourseExpandVO expand;

    public String getPublishName() {
        return Objects.nonNull(expand) ? expand.getLecturerName() : null;
    }
}
