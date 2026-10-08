package com.newzkl.platform.base.biz.store.model.vo.distribution;

import lombok.Data;

/**
 * StoreGoods 中的商品名称与图片快照
 */
@Data
public class StoreGoodsInfoVO {

    /**
     * 商品名称快照
     */
    private String name;

    /**
     * 商品图片快照
     */
    private String img;

}
