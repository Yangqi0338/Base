package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderDTOVideoAttributionTest {

    @Test
    void initKeepsVideoMarketingSource() {
        OrderCreateCommand command = new OrderCreateCommand();
        command.setOrderType(OrderEnum.OrderType.MEMBER);
        command.setVideoId(99L);
        OrderDTO order = new OrderDTO();

        order.init(command, 1L, List.of());

        assertThat(order.getVideoId()).isEqualTo(99L);
    }
}
