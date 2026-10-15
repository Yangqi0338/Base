package com.newzkl.platform.base.biz.order.facade.model.order;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单会员支付 RPC 入参
 *
 * <p>批量将订单由会员待支付流转为渠道商待支付</p>
 *
 * @author KC
 */
@Data
public class OrderMemberPayRpcReq implements Serializable {

    /**
     * 交易单号列表
     */
    @NotNull(message = "交易单号列表不能为空")
    private List<String> orderNoList;

    /**
     * 构造订单会员支付 RPC 入参
     *
     * @param orderNoList 交易单号列表
     * @return 订单会员支付 RPC 入参
     */
    public static OrderMemberPayRpcReq of(List<String> orderNoList) {
        OrderMemberPayRpcReq param = new OrderMemberPayRpcReq();
        param.setOrderNoList(orderNoList);
        return param;
    }
}
