package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.CciActivityApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 活动订单取消拦截测试
 *
 * <p>覆盖活动配置不支持取消(关联表售后限制项含 NO_CANCEL)时会员/渠道商两侧拒绝取消、普通单正常取消;
 * 拦截仅与"仅未支付可取消"叠加校验; 活动数据读源为活动订单关联表 (原订单快照列迁出)</p>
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
    private CciActivityApi cciActivityApi;

    @InjectMocks
    private OrderDomainImpl orderDomain;

    @Test
    @DisplayName("① 会员取消: 快照含 NO_CANCEL 拒绝且不改订单状态")
    void shouldRejectMemberCancelWhenNoCancelLimited() {
        givenOrder(List.of(CciActivityEnum.RefundFlag.NO_CANCEL));
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderDomain.cancelOrder(ORDER_NO, "不想要了"));

            assertEquals("该订单参与的活动不支持取消", ex.getMessage());
        }
        verify(orderRepository, never()).batchUpdateOrderState(anyList(), any(), any(), any());
    }

    @Test
    @DisplayName("② 会员取消普通单(快照空): 正常取消落 CLOSE")
    void shouldCancelWhenRefundLimitNull() {
        givenOrder(null);
        when(orderRepository.batchUpdateOrderState(anyList(), any(), any(), any())).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            orderDomain.cancelOrder(ORDER_NO, null);
        }

        verify(orderRepository).batchUpdateOrderState(anyList(),
                eq(OrderEnum.State.NEW), eq(OrderEnum.State.CLOSE), any());
        verify(purseApi).refundComboPay(ORDER_NO);
    }

    @Test
    @DisplayName("③ 渠道商取消: 快照含 NO_CANCEL 同口径拒绝(补齐)")
    void shouldRejectChannelCancelWhenNoCancelLimited() {
        givenOrder(List.of(CciActivityEnum.RefundFlag.NO_CANCEL));
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderDomain.channelCancelOrder(ORDER_NO, "渠道商取消"));

            assertEquals("该订单参与的活动不支持取消", ex.getMessage());
        }
        verify(orderRepository, never()).batchUpdateOrderState(anyList(), any(), any(), any());
    }

    @Test
    @DisplayName("④ 渠道商取消普通单(快照空): 正常取消落 CLOSE")
    void shouldChannelCancelWhenRefundLimitNull() {
        givenOrder(null);
        when(orderRepository.batchUpdateOrderState(anyList(), any(), any(), any())).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            orderDomain.channelCancelOrder(ORDER_NO, null);
        }

        verify(orderRepository).batchUpdateOrderState(anyList(),
                eq(OrderEnum.State.NEW), eq(OrderEnum.State.CLOSE), any());
    }

    @Test
    @DisplayName("⑤ 快照不含 NO_CANCEL: 仅退款限制不影响取消")
    void shouldCancelWhenLimitNotContainNoCancel() {
        givenOrder(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY));
        when(orderRepository.batchUpdateOrderState(anyList(), any(), any(), any())).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            orderDomain.cancelOrder(ORDER_NO, null);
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
     * 构造待取消订单
     *
     * @param refundLimitList 活动售后限制项 (关联表读源), 可空表示普通单
     */
    private void givenOrder(List<CciActivityEnum.RefundFlag> refundLimitList) {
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
        // 活动数据读源: 活动订单关联表 (普通单 activityId 空短路放行, 无关联记录返回空集)
        if (refundLimitList == null) {
            when(cciActivityApi.listOrderActivity(List.of(ORDER_ID))).thenReturn(List.of());
        } else {
            order.setExtColumn2(31L);
            CciOrderActivityDTO relation = new CciOrderActivityDTO();
            relation.setOrderId(ORDER_ID);
            relation.setRefundLimitList(refundLimitList);
            when(cciActivityApi.listOrderActivity(List.of(ORDER_ID))).thenReturn(List.of(relation));
        }
    }
}
