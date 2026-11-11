package com.newzkl.platform.base.biz.course.model.learning.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习发布人分页查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningPublisherQuery extends BizPageQuery {

    /**
     * 发布人名称, 模糊查询
     */
    private String publisherName;
}
