package com.newzkl.platform.base.biz.store.model.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 铺货列表随机分页查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DistributionRandomPageQuery extends PageQuery {
    /**
     * 类目ID集合
     *
     * @ext 服务端按 categoryId 解析的分类子树, 不参与报文解析
     */
    private List<Long> categoryIdList;
    public void setCategoryId(Long categoryId){
        this.categoryIdList = doWrapperList(categoryIdList, categoryId);
    }

    /**
     * 商品名称
     */
    private String goodsName;

    /**
     * 商品编码 (精确匹配, 冗余列 spu_code)
     */
    private String spuCode;

    /**
     * 铺货价左
     */
    private Money sellPriceL;

    /**
     * 铺货价右
     */
    private Money sellPriceR;

    /**
     * 是否推荐
     */
    private CommonEnum.YesOrNo isRecommended;
}
