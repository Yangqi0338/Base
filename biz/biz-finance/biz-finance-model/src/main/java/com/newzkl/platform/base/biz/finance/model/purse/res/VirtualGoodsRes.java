package com.newzkl.platform.base.biz.finance.model.purse.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 可用充值档位
 *
 * @author noah
 */
@Data
public class VirtualGoodsRes {

    /**
     * 虚拟商品 ID
     *
     * <p>下单时原样传回</p>
     */
    private String goodsId;

    /**
     * 档位名称
     */
    private String name;

    /**
     * 充值面额
     *
     * <p>配置档位按分存储, 出参 (元字符串) 由 JacksonConfig 装配</p>
     */
    private Money amount;
}
