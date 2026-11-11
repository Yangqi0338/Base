package com.newzkl.platform.base.biz.course.model.learning.res;

import com.newzkl.platform.base.common.core.model.annotation.JsonTranslate;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习分类出参
 *
 * <p>{@code id}/{@code createTime}/{@code updateTime} 继承自 {@code BaseRes}。</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningCategoryRes extends BaseRes {

    /**
     * 分类编号
     */
    private String categoryCode;

    /**
     * 分类名称
     */
    private String categoryName;

    /**
     * 分类图标URL
     */
    private String iconUrl;

    /**
     * 启用状态
     *
     * @ext 1-启用, 0-停用
     */
    @JsonTranslate(index = 1)
    private CommonEnum.YesOrNo isEnabled;
}
