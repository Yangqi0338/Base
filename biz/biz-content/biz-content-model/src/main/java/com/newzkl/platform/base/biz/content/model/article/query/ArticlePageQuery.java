package com.newzkl.platform.base.biz.content.model.article.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 文章分页查询入参
 *
 * <p>迁移自旧 {@code com.zkl.scm.admin.domain.contentManage.model.query.ArticlePageQuery},
 * 旧父类 {@code BusinessPageQuery} 换为 Base {@code PageQuery}。</p>
 *
 * <p>可见状态与排序标记汇聚自 {@code ArticleDAO} 原 {@code getLw}/{@code getLwByVisible}:
 * 可见状态为空时不追加条件, 排序标记非 true 时不追加排序。</p>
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
