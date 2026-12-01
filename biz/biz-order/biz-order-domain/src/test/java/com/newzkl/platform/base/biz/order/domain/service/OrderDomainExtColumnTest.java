package com.newzkl.platform.base.biz.order.domain.service;

import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.service.impl.OrderDomainImpl;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;

/**
 * 订单扩展列落库推导测试
 *
 * <p>覆盖 ext_column1 按 ext_column2 (活动ID, 泛化扩展列) 推导落库口径:
 * 普通订单 ext_column2 不存值且 ext_column1=1, 活动订单 ext_column2 存活动ID且 ext_column1=2;
 * 订单表活动命名列 (activity_id/activity_no/order_category) 已删除, 活动数据本体归活动订单关联表</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单扩展列落库推导")
class OrderDomainExtColumnTest {

    private static final Long ACTIVITY_ID = 3001L;

    @Mock
    private OrderRepository orderRepository;

    @Test
    @DisplayName("普通订单(ext_column2 空): ext_column1=1, ext_column2 不存值")
    void shouldDeriveNormalOrderExtColumns() {
        OrderDomainImpl domain = new OrderDomainImpl(orderRepository, null, null, null, null, null, null, null, null, null, null);
        OrderRes orderRes = new OrderRes();
        orderRes.setSkuOrderList(List.of());

        domain.orderAggSave(orderRes);

        ArgumentCaptor<OrderDTO> captor = ArgumentCaptor.forClass(OrderDTO.class);
        verify(orderRepository).orderSave(captor.capture());
        assertEquals(1, captor.getValue().getExtColumn1());
        assertNull(captor.getValue().getExtColumn2());
    }

    @Test
    @DisplayName("活动订单(ext_column2=活动ID): ext_column1=2, ext_column2 保持活动ID")
    void shouldDeriveActivityOrderExtColumns() {
        OrderDomainImpl domain = new OrderDomainImpl(orderRepository, null, null, null, null, null, null, null, null, null, null);
        OrderRes orderRes = new OrderRes();
        orderRes.setExtColumn2(ACTIVITY_ID);
        orderRes.setSkuOrderList(List.of());

        domain.orderAggSave(orderRes);

        ArgumentCaptor<OrderDTO> captor = ArgumentCaptor.forClass(OrderDTO.class);
        verify(orderRepository).orderSave(captor.capture());
        assertEquals(2, captor.getValue().getExtColumn1());
        assertEquals(ACTIVITY_ID, captor.getValue().getExtColumn2());
    }
}
