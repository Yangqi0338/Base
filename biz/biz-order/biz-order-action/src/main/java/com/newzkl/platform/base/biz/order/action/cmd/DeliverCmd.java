package com.newzkl.platform.base.biz.order.action.cmd;

import lombok.Data;

/**
 * @author KC
 * 
 * @date
 */
public class DeliverCmd {
    @Data
    public static class OrderDeliverReq {
        /**
         * 订单ID
         */
        private String orderNo;
    }
}
