package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.freight.FreightDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.Deliver;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.req.DeliverCodeCommand;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.DeliverVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.constant.DeliverErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 修改物流-订单状态守卫测试
 *
 * <p>覆盖收货前放行、收货后拦截、发货单不存在、负数 ID 删除归正</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("修改物流-订单状态守卫")
class OrderDomainDeliverEditGuardTest {

    /** 发货单ID */
    private static final Long DELIVER_ID = 9001L;
    /** 订单号 */
    private static final String ORDER_NO = "O202610300000000001";

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RefundRepository refundRepository;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private SupplierApi supplierApi;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private PayApi balancePayApi;
    @Mock
    private FreightDomain freightDomain;
    @Mock
    private SettleDomain settleDomain;

    @InjectMocks
    private OrderDomainImpl orderDomain;

    @Test
    @DisplayName("① 待收货: 允许修改物流单号")
    void shouldAllowEditWhenWaitReceive() {
        givenDeliver();
        givenOrder(OrderEnum.State.WAIT_RECEIVE);

        orderDomain.deliverEdit(command(DELIVER_ID));

        ArgumentCaptor<Deliver> captor = ArgumentCaptor.forClass(Deliver.class);
        verify(orderRepository).deliverSave(captor.capture());
        assertEquals(DELIVER_ID, captor.getValue().getId(), "发货单 ID 应原样落库");
        assertEquals("YT1234567890", captor.getValue().getExpressNo(), "单号应更新");
    }

    @Test
    @DisplayName("② 待发货(拆单未发完): 允许修改已发包裹的物流")
    void shouldAllowEditWhenWaitDeliver() {
        givenDeliver();
        givenOrder(OrderEnum.State.WAIT_DELIVER);

        orderDomain.deliverEdit(command(DELIVER_ID));

        verify(orderRepository).deliverSave(any(Deliver.class));
    }

    @Test
    @DisplayName("③ 已收货: 拒绝修改且不落库")
    void shouldRejectEditWhenDownReceive() {
        givenDeliver();
        givenOrder(OrderEnum.State.DOWN_RECEIVE);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderDomain.deliverEdit(command(DELIVER_ID)));

        assertEquals(DeliverErrorCode.DELIVER_EDIT_STATE_CANNOT.getCode(), ex.getCode(), "应返回状态不允许错误码");
        verify(orderRepository, never()).deliverSave(any());
    }

    @Test
    @DisplayName("④ 已完成: 拒绝修改")
    void shouldRejectEditWhenSuccess() {
        givenDeliver();
        givenOrder(OrderEnum.State.SUCCESS);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderDomain.deliverEdit(command(DELIVER_ID)));

        assertEquals(DeliverErrorCode.DELIVER_EDIT_STATE_CANNOT.getCode(), ex.getCode());
        verify(orderRepository, never()).deliverSave(any());
    }

    @Test
    @DisplayName("⑤ 已关闭: 拒绝修改与删除")
    void shouldRejectEditAndDeleteWhenClose() {
        givenDeliver();
        givenOrder(OrderEnum.State.CLOSE);

        assertThrows(BusinessException.class, () -> orderDomain.deliverEdit(command(DELIVER_ID)));
        assertThrows(BusinessException.class, () -> orderDomain.deliverEdit(command(-DELIVER_ID)));

        verify(orderRepository, never()).deliverSave(any());
        verify(orderRepository, never()).deliverDelete(anyLong());
    }

    @Test
    @DisplayName("⑥ 发货单不存在: 拒绝而不是静默更新")
    void shouldRejectWhenDeliverMissing() {
        when(orderRepository.deliver(anyLong())).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> orderDomain.deliverEdit(command(DELIVER_ID)));

        assertEquals(BaseErrorCode.NODATA.getCode(), ex.getCode(), "应返回发货单不存在");
        verify(orderRepository, never()).order(any());
        verify(orderRepository, never()).deliverSave(any());
    }

    @Test
    @DisplayName("⑦ 负数 ID: 归一为正数并删除发货单")
    void shouldDeleteWithPositiveId() {
        givenDeliver();
        givenOrder(OrderEnum.State.WAIT_RECEIVE);

        orderDomain.deliverEdit(command(-DELIVER_ID));

        verify(orderRepository).deliverDelete(DELIVER_ID);
        verify(orderRepository, never()).deliverSave(any());
    }

    @Test
    @DisplayName("⑧ 待收货改单号: 投递微信发货重新上报")
    void shouldPublishWxResendWhenEditWaitReceive() {
        givenDeliver();
        givenOrder(OrderEnum.State.WAIT_RECEIVE);

        orderDomain.deliverEdit(command(DELIVER_ID));

        verify(localMessageApi).publishWxShippingUpload(ORDER_NO, true);
    }

    @Test
    @DisplayName("⑨ 待发货(拆单未发完)改单号: 不投递, 等整单发完统一上报")
    void shouldNotPublishWxWhenEditWaitDeliver() {
        givenDeliver();
        givenOrder(OrderEnum.State.WAIT_DELIVER);

        orderDomain.deliverEdit(command(DELIVER_ID));

        verify(localMessageApi, never()).publishWxShippingUpload(anyString(), anyBoolean());
    }

    @Test
    @DisplayName("⑩ 删除发货单: 不投递")
    void shouldNotPublishWxWhenDelete() {
        givenDeliver();
        givenOrder(OrderEnum.State.WAIT_RECEIVE);

        orderDomain.deliverEdit(command(-DELIVER_ID));

        verify(localMessageApi, never()).publishWxShippingUpload(anyString(), anyBoolean());
    }

    /**
     * 构造发货单查询返回
     */
    private void givenDeliver() {
        DeliverVO deliver = new DeliverVO();
        deliver.setId(DELIVER_ID);
        deliver.setOrderNo(ORDER_NO);
        deliver.setExpressNo("YT0000000000");
        deliver.setExpressCompanyName("圆通速递");
        when(orderRepository.deliver(anyLong())).thenReturn(deliver);
    }

    /**
     * 构造指定状态的订单返回
     *
     * @param state 订单状态
     */
    private void givenOrder(OrderEnum.State state) {
        OrderDTO order = new OrderDTO();
        order.setOrderNo(ORDER_NO);
        order.setOrderState(state);
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order);
    }

    /**
     * 构造修改物流入参
     *
     * @param id 发货单 ID, 负数表示删除
     * @return 入参
     */
    private DeliverCodeCommand command(Long id) {
        DeliverCodeCommand command = new DeliverCodeCommand();
        command.setId(id);
        command.setExpressCompanyName("圆通速递");
        command.setExpressNo("YT1234567890");
        return command;
    }
}
