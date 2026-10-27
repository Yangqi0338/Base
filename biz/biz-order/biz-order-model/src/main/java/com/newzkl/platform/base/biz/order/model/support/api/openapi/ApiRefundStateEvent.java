package com.newzkl.platform.base.biz.order.model.support.api.openapi;

import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 售后状态变更通知事件
 *
 
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ApiRefundStateEvent implements Serializable {

    /**
     * 售后单ID
     */
    private Long refundId;

    /**
     * 原售后单状态
     */
    private RefundEnum.State sourceState;

    /**
     * 新售后单状态
     */
    private RefundEnum.State newState;
}
