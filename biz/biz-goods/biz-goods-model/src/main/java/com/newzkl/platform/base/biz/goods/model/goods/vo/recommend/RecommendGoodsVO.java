package com.newzkl.platform.base.biz.goods.model.goods.vo.recommend;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 推荐位商品视图对象
 *
 * <p>推荐位回显用, 含 SPU 展示信息。</p>
 */
@Data
public class RecommendGoodsVO {

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 商品SPU ID
     */
    private Long spuId;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品标题
     */
    private String title;

    /**
     * 商品主图
     */
    private String img;

    /**
     * 销售价
     */
    private Money salePrice;

    /**
     * 排序号(0起, 越小越靠前)
     */
    private Integer sort;
}
