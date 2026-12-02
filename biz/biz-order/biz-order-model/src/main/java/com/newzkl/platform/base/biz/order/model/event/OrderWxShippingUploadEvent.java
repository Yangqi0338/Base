package com.newzkl.platform.base.biz.order.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 微信小程序发货信息上报事件
 *
 * <p>整单发货完成或已发货订单修改物流时投递, 消费端按订单号重新组装发货信息上报微信。</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderWxShippingUploadEvent implements Serializable {

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 是否重新发货(改物流触发)
     *
     * <p>true 时微信侧订单已是已发货, 反查单号按已发货状态查</p>
     */
    private boolean resend;
}
