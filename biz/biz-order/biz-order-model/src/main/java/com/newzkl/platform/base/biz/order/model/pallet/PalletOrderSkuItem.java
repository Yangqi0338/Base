package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘订单商品项
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletOrderSkuItem {
    private String outSpuId;
    private String outSkuId;
    private String channelType;
    private String itemCode;
    private Integer num;
    private Money price;
}