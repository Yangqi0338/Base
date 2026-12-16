package com.newzkl.platform.base.biz.order.facade.model.order;

import lombok.Data;

import java.io.Serializable;

/**
 * 按结算单主键反查订单 RPC 查询
 *
 * <p>结算完成事件不含订单维度, 订阅方经此按结算单反查归属订单主键集</p>
 *
 * @author noah
 */
@Data
public class SettleRecordOrderRpcQuery implements Serializable {

    /**
     * 结算单主键
     */
    private Long settleRecordId;

    /**
     * 构造按结算单主键反查订单 RPC 查询
     *
     * @param settleRecordId 结算单主键
     * @return 按结算单主键反查订单 RPC 查询
     */
    public static SettleRecordOrderRpcQuery of(Long settleRecordId) {
        SettleRecordOrderRpcQuery query = new SettleRecordOrderRpcQuery();
        query.setSettleRecordId(settleRecordId);
        return query;
    }
}
