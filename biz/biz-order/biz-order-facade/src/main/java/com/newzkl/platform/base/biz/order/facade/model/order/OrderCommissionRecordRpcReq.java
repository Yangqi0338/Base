package com.newzkl.platform.base.biz.order.facade.model.order;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 订单分佣总额回填 RPC 入参
 *
 * <p>分佣发放完成后把已入账的余额/CCI 总额回填订单冗余列, 幂等可重复覆盖</p>
 *
 * @author noah
 */
@Data
public class OrderCommissionRecordRpcReq implements Serializable {

    /**
     * 交易单号
     */
    @NotBlank(message = "交易单号不能为空")
    private String orderNo;

    /**
     * 分佣余额总额
     */
    private Money balanceTotal;

    /**
     * 分佣 CCI 总额
     */
    private Money cciTotal;

    /**
     * 构造订单分佣总额回填 RPC 入参
     *
     * @param orderNo      交易单号
     * @param balanceTotal 分佣余额总额
     * @param cciTotal     分佣 CCI 总额
     * @return 回填入参
     */
    public static OrderCommissionRecordRpcReq of(String orderNo, Money balanceTotal, Money cciTotal) {
        OrderCommissionRecordRpcReq req = new OrderCommissionRecordRpcReq();
        req.setOrderNo(orderNo);
        req.setBalanceTotal(balanceTotal);
        req.setCciTotal(cciTotal);
        return req;
    }
}
