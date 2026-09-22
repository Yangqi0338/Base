package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

/**
 * 门店随机铺货商品 RPC 出参
 *
 * <p>只保留个人主页商品卡渲染所需字段</p>
 *
 * @author KC
 */
@Data
public class StoreGoodsRandomRpcRes extends BaseRes {

    /**
     * 商品ID
     */
    private Long goodsId;

    /**
     * spu.id
     */
    private Long spuId;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品图片
     */
    private String img;

    /**
     * 销售价
     */
    private Money sellPrice;
}