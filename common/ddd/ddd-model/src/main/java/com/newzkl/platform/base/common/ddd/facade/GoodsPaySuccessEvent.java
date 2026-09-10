package com.newzkl.platform.base.common.ddd.facade;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/12/1919:43
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GoodsPaySuccessEvent implements Serializable {
    /**
     * 订单ID(主键)
     */
    private Long orderId;
    /**
     * SKU订单分润信息
     */
    private List<SkuOrderMessageVO> skuOrderList;
    /**
     * 交易单支付成功信息
     */
    private List<OrderMessageVO> spuOrderList;
    /**
     * 业务真实发生时间(支付成功时刻; BI 宽表 eventTime 口径)
     */
    private LocalDateTime occurredAt;
}
