package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * @Description: 商品信息
 * @Author: niu
 * @Date: 2022/4/22 16:59
 */
@Data
public class GoodsVO implements Serializable {

    /**
     * 铺货表idID
     */
    private Long storeGoodsId;
    /**
     * skuId
     */
    private Long skuId;

    /**
     * 购买数量
     */
    private Integer num;
    private Money price;
}
