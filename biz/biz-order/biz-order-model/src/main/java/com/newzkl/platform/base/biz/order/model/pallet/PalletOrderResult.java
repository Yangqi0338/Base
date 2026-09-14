package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘订单创建结果
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletOrderResult {
    /**
     * 第三方订单号
     */
    private String palletOrderNum;
    /**
     * 订单状态
     */
    private OrderEnum.State orderState;
    /**
     * 运费
     */
    private Money freightAmount;
    /**
     * 总金额
     */
    private Money totalAmount;
}