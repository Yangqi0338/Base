package com.newzkl.platform.base.biz.course.model.learning.query;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习分类分页查询
 *
 * <p>原型分类列表无筛选栏, 暂仅分页能力, 后续需要筛选时再补字段</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LearningCategoryQuery extends BizPageQuery {
}
