package com.newzkl.platform.base.biz.content.model.article.query;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 文章查询入参
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ArticleQuery extends PageQuery implements Serializable {

    /**
     * 文章标题
     */
    private String title;

    /**
     * 分类ID
     */
    @NotNull(message = "分类ID不能为空")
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
     */
    private Integer isVisible;
}
