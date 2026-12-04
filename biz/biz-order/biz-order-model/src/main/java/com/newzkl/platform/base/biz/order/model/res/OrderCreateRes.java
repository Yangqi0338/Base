package com.newzkl.platform.base.biz.order.model.res;

import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author KC
 * 
 * @date
 */
@Data
@NoArgsConstructor
public class OrderCreateRes implements Serializable {
    /**
     * 交易单ID
     */
    private Long orderId;
    private String orderNo;
    /**
     * 订单业务区分类型
     *
     * @ext 下单入参原样回显, 未传时为 null; 预下单缓存随单保存
     */
    private String bizType;
    /**
     * 订单业务参数
     *
     * @ext 下单入参原样回显, 未传时为 null; 预下单缓存随单保存
     */
    private String bizParam;
    /**
     * 交易单状态
     */
    private OrderEnum.State orderState;
    /**
     * 交易单聚合
     */
    private OrderRes orderAgg;

    /**
     * 支付倒计时
     */
    private Long remainTime;


    public OrderCreateRes(Long orderId, String orderNo, OrderEnum.State orderState, OrderRes orderAgg) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.orderState = orderState;
        this.orderAgg = orderAgg;
    }
}
