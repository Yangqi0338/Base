package com.newzkl.platform.base.biz.store.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;

/**
 * @author niu
 * @description: 铺货商品信息
 * @date 2024/4/2 14:51
 */
@Data
public class DistributionGoodsInfoVO {

    /** 商品名称，铺货时写入门店商品快照 */
    private String name;

    /** 商品图片，铺货时写入门店商品快照 */
    private String img;

    private String title;

    private SpuEnum.DeliverTimeType deliverTimeType;

    private Integer maxDeliverDay;

    /**
     * skuId
     */
    private Long skuId = 0L;

    /**
     * 商品id
     */
    private Long spuId;

    /**
     * 销售价格
     */
    private Money sellPrice;

    /**
     * 市场id
     */
    private Long marketId;

    /** 分类ID */
    private Long categoryId;

    /**
     * 零售价(渠道商的供货价)
     */
    private Money unitPrice;

    private StoreGoodsEnum.Source source;

}
