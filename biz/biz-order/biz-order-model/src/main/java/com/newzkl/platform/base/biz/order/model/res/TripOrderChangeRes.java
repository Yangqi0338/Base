package com.newzkl.platform.base.biz.order.model.res;

import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 订单状态巡检变更结果
 *
 
 *
 * @author KC
 */
@Data
public class TripOrderChangeRes {

    private List<Item> orderStateChange;

    public TripOrderChangeRes() {
        this.orderStateChange = new ArrayList<>();
    }

    @Data
    public static class Item {
        public Item(Long orderId, OrderEnum.State sourceState, OrderEnum.State newState) {
            this.orderId = orderId;
            this.sourceState = sourceState;
            this.newState = newState;
        }
        /**
         * 交易单ID
         */
        private Long orderId;
        /**
         * 原订单状态
         */
        private OrderEnum.State sourceState;
        /**
         * 新订单状态
         */
        private OrderEnum.State newState;
    }
}
