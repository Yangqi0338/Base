package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 订单超时关闭事件
 *
 * <p>下单后延迟投递, 到期由消费端按订单号关单。</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderExpireCloseEvent implements Serializable {

    /**
     * 订单号
     */
    private String orderNo;
}
