package com.newzkl.platform.base.biz.order.model.res;


import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * @author KC
 * 
 * @date
 */
@Data
@AllArgsConstructor
public class CompleteSkuOrderRes {
    /**
     * 待结算SKU订单 ID 信息
     */
    private List<Long> waitSettlementOrderId;
    /**
     * 待结算SKU订单信息
     */
    private List<SkuOrderDTO> waitSettlementOrder;

    /**
     * 结算类型
     */
    private EarningsEnum.SettleType settleType;
}
