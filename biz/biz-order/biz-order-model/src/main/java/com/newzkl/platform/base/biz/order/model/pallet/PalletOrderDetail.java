package com.newzkl.platform.base.biz.order.model.pallet;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 货盘订单详情
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletOrderDetail {
    private String palletOrderNum;
    private String orderNum;
    private OrderEnum.State orderState;
    private Money totalAmount;
    private Money freightAmount;
    private String shipName;
    private String shipPhone;
    private String shipAddress;
    private String expressCompany;
    private String expressNo;
    private LocalDateTime createTime;
    private LocalDateTime payTime;
    private LocalDateTime deliverTime;
}