package com.newzkl.platform.base.biz.content.model.article.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 文章分页查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ArticlePageQuery extends PageQuery implements Serializable {

    /**
     * 文章标题(模糊匹配)
     */
    private String title;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 创建时间左
     */
    private String createTimeL;

    /**
     * 创建时间右
     */
    private String createTimeR;

    /**
     * 是否可见(0-不可见, 1-可见)
     * @ext 汇聚自原 getLw/getLwByVisible 的固定可见条件, 为空时不追加条件
     */
    private Integer isVisible;

    /**
     * 是否按创建时间倒序
     * @ext 仅分页与列表查询置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderByCreateTimeDesc;
}
