package com.newzkl.platform.base.biz.course.model.learning.query;

import com.newzkl.platform.base.biz.course.model.course.enums.LearningChannel;
import com.newzkl.platform.base.biz.course.model.course.enums.LearningContentSortType;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 学习内容分页查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningContentQuery extends BizPageQuery {

    /**
     * 内容标题, 模糊查询
     */
    private String title;

    /**
     * 内容编号, 精确查询
     */
    private String contentNo;

    /**
     * 上下架状态
     *
     * @ext 1-已上架, 0-已下架; 为空查全部
     */
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 内容分类ID集合, 精确查询
     */
    private List<Long> categoryIds;

    /**
     * 发布渠道集合, 精确查询
     */
    private List<LearningChannel> channels;

    /**
     * 排序方式
     *
     * @ext 为空按综合排序; 仅可见侧列表端点生效
     */
    private LearningContentSortType sortType;
}
