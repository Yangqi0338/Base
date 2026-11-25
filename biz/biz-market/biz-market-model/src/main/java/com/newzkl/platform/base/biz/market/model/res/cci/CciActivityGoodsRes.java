package com.newzkl.platform.base.biz.market.model.res.cci;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * C 端 CCI 分销活动商品列表出参
 *
 * <p>商品信息为选品时的快照 (名称/主图/销售价), 展示价与下单计价一致</p>
 *
 * @author noah
 */
@Data
public class CciActivityGoodsRes {

    /**
     * 活动商品行 ID
     */
    private Long id;

    /**
     * SPU ID
     * @ext 下单时随活动 id 传订单侧
     */
    private Long spuId;

    /**
     * SKU ID
     */
    private Long skuId;

    /**
     * 商品名称 (快照)
     */
    private String goodsName;

    /**
     * 商品主图 (快照)
     */
    private String mainImg;

    /**
     * 销售价 (快照)
     */
    private Money salePrice;

    /**
     * 分佣 CCI 个数
     * @ext 报单人成功下单后本人可得的 CCI 个数
     */
    private Money commissionCci;
}
