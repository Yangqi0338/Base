package com.newzkl.platform.base.biz.course.model.learning.query;

import lombok.Data;

/**
 * 按分类查可见学习内容查询项
 *
 * <p>批量按分类查内容的入参项, 每项声明一个分类及该分类要取的内容条数</p>
 *
 * @author noah
 */
@Data
public class LearningCategoryContentQuery {

    /**
     * 分类主键
     */
    private Long categoryId;

    /**
     * 查询条数
     *
     * @ext 为空或非正取默认条数, 超过上限静默截断
     */
    private Integer limit;
}
