package com.newzkl.platform.base.biz.goods.model.goods.query.brand;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.util.List;

/**
* 品牌
* @author fang
*/
@Data
public class BrandPageQuery extends BizPageQuery {

    /**
     * 品牌名称
     */
    private String name;
    /**
     * 分类ID
     */
    private Long categoryId;
    /**
     * 匹配用分类 ID
     *
     * <p>不参与过滤, 只用于给每条品牌回填 {@code isSelected}: 品牌的
     * {@code categoryIdList} 含此 ID 即为已关联; 缺省时全部标否。
     * 要只取某分类下已关联品牌, 仍用 {@code categoryId}</p>
     */
    private Long matchCategoryId;
}
