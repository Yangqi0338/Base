package com.newzkl.platform.base.biz.store.model.req;


import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsInfo;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 修改商品数据
 */
@Data
public class DistributionsUpdateReq {

    /**
     * id
     */
    private Long id;

    /**
     * 状态
     */
    private StoreGoodsEnum.State goodsState;

    /**
     * 商品信息
     */
    private StoreGoodsInfo goodsInfo;

    /**
     * 零售价
     */
    private Money sellPrice;

}