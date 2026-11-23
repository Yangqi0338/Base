package com.newzkl.platform.base.biz.course.model.course.enums;

import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 学习内容排序方式枚举
 *
 * <p>供应商/渠道商端学习中心列表的排序 tab, 排序 SQL 按枚举在仓储实现侧拼装</p>
 *
 * @author noah
 */
@Getter
@AllArgsConstructor
public enum LearningContentSortType implements IEnum<Integer> {

    /**
     * 综合排序, 运营排序值倒序、近7天发布优先、发布时间倒序
     */
    COMPREHENSIVE(1, "综合排序"),

    /**
     * 最新发布, 发布时间倒序
     */
    LATEST(2, "最新发布"),

    /**
     * 最多学习, 热度指数倒序(热度含 UV 访问计分)
     */
    MOST_LEARNED(3, "最多学习"),
    ;

    private final Integer code;
    private final String value;
}
