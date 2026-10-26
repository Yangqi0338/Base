package com.newzkl.platform.base.biz.goods.model.goods.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.util.List;

/**
 * 品牌
 * @author fang
 */
@Data
public class BrandDTO extends BaseRes {

     /**
     * 添加人
     */
     private Long accountId;
     /**
     * 名称
     */
     private String name;
     /**
     * LOGO
     */
     private String logo;
    /**
     * 已绑定的分类 ID 集合
     *
     * <p>出参为数组, 元素按全局 Long→String 序列化为字符串</p>
     */
    private List<Long> categoryIdList;
    /**
     * 是否已关联本次匹配的分类
     *
     * <p>仅 {@code brandPage} 传 {@code matchCategoryId} 时回填: 1 已关联, 0 未关联;
     * 该字段不落库, 由品牌自身的 {@code categoryIdList} 现场判定</p>
     */
    private CommonEnum.YesOrNo isSelected;
}