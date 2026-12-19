package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 活动订单取消拦截测试
 *
 * <p>覆盖订单业务扩展点取消挂点: 扩展点在位时全单透传挂点(自守卫在插件), 挂点抛业务异常整单拦截且不改订单状态,
 * 扩展点放行正常落 CLOSE; 拦截仅与"仅未支付可取消"叠加校验; 活动业务语义断言在 plugin-activity CciOrderBizExtTest</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CCI 活动订单取消拦截")
class OrderDomainCciCancelGuardTest {

    /** 订单号 */
    private static final String ORDER_NO = "O202611250000000003";
    /** 订单ID */
    private static final Long ORDER_ID = 88003L;

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private PurseApi purseApi;
    @Mock
    private OrderBizExt orderBizExt;

    private OrderDomainImpl orderDomain;

    @BeforeEach
    void setUp() {
        orderDomain = new OrderDomainImpl(orderRepository, null, null, null, localMessageApi, null, null, null, null,
                purseApi, null);
        ReflectionTestUtils.setField(orderDomain, "orderBizExtList", List.of(orderBizExt));
    }

    @Test
    @DisplayName("① 会员取消: 扩展点拦截(活动插件判定禁取消)且不改订单状态")
    void shouldRejectMemberCancelWhenExtIntercepts() {
        givenOrder(true);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderDomain.cancelOrder(ORDER_NO, "不想要了"));

            assertEquals("该订单参与的活动不支持取消", ex.getMessage());
        }
        verify(orderRepository, never()).batchUpdateOrderState(anyList(), any(), any(), any());
    }

    @Test
    @DisplayName("② 会员取消·扩展点放行: 正常取消落 CLOSE")
    void shouldCancelWhenExtPasses() {
        givenOrder(false);
        when(orderRepository.batchUpdateOrderState(anyList(), any(), any(), any())).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            orderDomain.cancelOrder(ORDER_NO, null);
        }

        verify(orderRepository).batchUpdateOrderState(anyList(),
                eq(OrderEnum.State.NEW), eq(OrderEnum.State.CLOSE), any());
        verify(purseApi).refundComboPay(ORDER_NO);
    }

    @Test
    @DisplayName("③ 渠道商取消: 扩展点拦截同口径拒绝(补齐)")
    void shouldRejectChannelCancelWhenExtIntercepts() {
        givenOrder(true);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderDomain.channelCancelOrder(ORDER_NO, "渠道商取消"));

            assertEquals("该订单参与的活动不支持取消", ex.getMessage());
        }
        verify(orderRepository, never()).batchUpdateOrderState(anyList(), any(), any(), any());
    }

    @Test
    @DisplayName("④ 渠道商取消·扩展点放行: 正常取消落 CLOSE")
    void shouldChannelCancelWhenExtPasses() {
        givenOrder(false);
        when(orderRepository.batchUpdateOrderState(anyList(), any(), any(), any())).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            orderDomain.channelCancelOrder(ORDER_NO, null);
        }

        verify(orderRepository).batchUpdateOrderState(anyList(),
                eq(OrderEnum.State.NEW), eq(OrderEnum.State.CLOSE), any());
    }

    /**
     * mock 登录上下文(取消链路落操作人)
     */
    private MockedStatic<SecurityUtils> mockSecurity() {
        MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getAccountId).thenReturn(99L);
        return security;
    }

    /**
     * 构造待取消订单并配置扩展点取消挂点行为
     *
     * @param intercept true=扩展点抛业务异常拦截 (活动插件判定禁取消), false=放行
     */
    private void givenOrder(boolean intercept) {
        OrderDTO order = new OrderDTO();
        order.setId(ORDER_ID);
        order.setOrderNo(ORDER_NO);
        order.setOrderState(OrderEnum.State.NEW);
        when(orderRepository.order(any(OrderQuery.class))).thenReturn(order);
        SkuOrderDTO skuOrder = new SkuOrderDTO();
        skuOrder.setSkuId(1L);
        Page<SkuOrderDTO> page = new Page<>();
        page.setRecords(List.of(skuOrder));
        when(orderRepository.skuOrderList(any())).thenReturn(page);
        // 取消挂点全单透传 (Base 无门控, 普通单自守卫在插件)
        if (intercept) {
            doThrow(new BusinessException(BaseErrorCode.CUSTOM, "该订单参与的活动不支持取消"))
                    .when(orderBizExt).preCancelCheck(any());
        }
    }
}
