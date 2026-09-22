package com.newzkl.platform.base.biz.market.model.vo.relation;

import lombok.Data;

/**
 * 市场商品关系表中的商品信息
 */
@Data
public class StoreGoodsInfoVO {

    /**
     * 虚拟销量 (spu.virtual_sale_num 铺货时快照)
     */
    private Integer virtualSaleNum;

}
