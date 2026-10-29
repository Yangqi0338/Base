package com.newzkl.platform.base.biz.content.model.articlecategory.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.biz.content.model.enums.RecommendGroupEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * 文章分类分页查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ArticleCategoryQuery extends BizPageQuery implements Serializable {

    /**
     * 分类名称(模糊匹配)
     */
    private String name;

    private List<RecommendGroupEnum> recommendGroups;

    /**
     * 是否启用
     */
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 是否按排序值升序、创建时间倒序
     * @ext 仅分页查询置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderBySortAndCreateTime;
}
