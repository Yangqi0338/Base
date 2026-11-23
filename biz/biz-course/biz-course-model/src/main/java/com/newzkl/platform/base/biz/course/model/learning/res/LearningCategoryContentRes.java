package com.newzkl.platform.base.biz.course.model.learning.res;

import lombok.Data;

import java.util.List;

/**
 * 按分类分组的学习内容视图
 *
 * <p>批量按分类查内容的出参项, 与入参查询项一一对应, 分类下无可见内容时内容列表返回空集合</p>
 *
 * @author noah
 */
@Data
public class LearningCategoryContentRes {

    /**
     * 分类主键
     */
    private Long categoryId;

    /**
     * 分类下的可见内容列表
     */
    private List<LearningContentRes> contents;
}
