package com.newzkl.platform.base.biz.course.model.learning.res;

import com.newzkl.platform.base.common.core.model.annotation.JsonTranslate;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习发布人出参
 *
 * <p>{@code id}/{@code createTime}/{@code updateTime} 继承自 {@code BaseRes}。</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningPublisherRes extends BaseRes {

    /**
     * 发布人名称
     */
    private String publisherName;

    /**
     * 发布人头像URL
     */
    private String avatarUrl;

    /**
     * 启用状态
     *
     * @ext 1-启用, 0-停用
     */
    @JsonTranslate(index = 1)
    private CommonEnum.YesOrNo isEnabled;
}
