package com.newzkl.platform.base.biz.goods.model.goods.vo.recommend;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 推荐位商品视图对象
 *
 * <p>推荐位回显用, 含 SPU 展示信息与归属渠道商/门店名称。</p>
 */
@Data
public class RecommendGoodsVO {

    /**
     * 渠道商ID
     * @ext 商品归属渠道商, 与维护人 (account_id) 分离
     */
    private Long channelId;

    /**
     * 渠道商名称
     */
    private String channelName;

    /**
     * 门店ID
     */
    private Long storeId;

    /**
     * 店铺名称
     */
    private String storeName;

    /**
     * 商品SPU ID
     */
    private Long spuId;

    /**
     * 商品ID
     */
    private Long goodsId;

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
