package com.newzkl.platform.base.biz.store.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.Data;

@Data
public class StateNotifyDTO {

    /**
     * 商品状态
     * @see StoreGoodsEnum.State
     */
    private StoreGoodsEnum.State goodsState;

    /**
     * 下架子状态
     * @see StoreGoodsEnum.SubState
     */
    private StoreGoodsEnum.SubState subState;

    private Long channelId;

    /**
     * 铺货id
     */
    private Long distributionId;

    /**
     * 商品id
     */
    private Long goodsId;

}
