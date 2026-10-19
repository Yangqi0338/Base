package com.newzkl.platform.base.biz.order.domain.statemachine;

import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 三实体状态机转移矩阵测试。
 *
 * <p>覆盖: 正常主链、关单兜底、from 为 null 的无条件更新、from == to 幂等、非法回退与终态锁定、
 * 事件推导一致性。</p>
 *
 * @author KC
 */
class StateMachineTransitionsTest {

    /**
     * 订单主链: 下单 -> C 端支付 -> 渠道支付 -> 派发 -> 发货 -> 收货 -> 完成
     */
    @Test
    void orderMainChainShouldPass() {
        OrderEnum.State state = OrderEnum.State.NEW;
        state = OrderStateMachine.next(state, OrderStateMachine.Event.SUBMIT);
        assertEquals(OrderEnum.State.MEMBER_WAIT_PAY, state);
        state = OrderStateMachine.next(state, OrderStateMachine.Event.MEMBER_PAY);
        assertEquals(OrderEnum.State.CHANNEL_WAIT_PAY, state);
        state = OrderStateMachine.next(state, OrderStateMachine.Event.CHANNEL_PAY);
        assertEquals(OrderEnum.State.SENDING, state);
        state = OrderStateMachine.next(state, OrderStateMachine.Event.DISPATCH);
        assertEquals(OrderEnum.State.WAIT_DELIVERY, state);
        state = OrderStateMachine.next(state, OrderStateMachine.Event.DELIVER);
        assertEquals(OrderEnum.State.WAIT_RECEIVE, state);
        state = OrderStateMachine.next(state, OrderStateMachine.Event.RECEIVE);
        assertEquals(OrderEnum.State.DOWN_RECEIVE, state);
        state = OrderStateMachine.next(state, OrderStateMachine.Event.COMPLETE);
        assertEquals(OrderEnum.State.SUCCESS, state);
        assertTrue(OrderStateMachine.isTerminal(state));
    }

    /**
     * 订单: null 源态仅校验目标态, 同态幂等放行
     */
    @Test
    void orderNullFromAndSameStateShouldPass() {
        assertTrue(OrderStateMachine.canTransit(null, OrderEnum.State.SENDING));
        assertTrue(OrderStateMachine.canTransit(null, OrderEnum.State.CLOSE));
        assertTrue(OrderStateMachine.canTransit(OrderEnum.State.SUCCESS, OrderEnum.State.SUCCESS));
        assertFalse(OrderStateMachine.canTransit(null, null));
    }

    /**
     * 订单: 非法回退、跳级与终态再改必须拒绝
     */
    @Test
    void orderIllegalTransitionsShouldReject() {
        assertFalse(OrderStateMachine.canTransit(OrderEnum.State.SUCCESS, OrderEnum.State.SENDING));
        assertFalse(OrderStateMachine.canTransit(OrderEnum.State.NEW, OrderEnum.State.WAIT_RECEIVE));
        assertFalse(OrderStateMachine.canTransit(OrderEnum.State.CLOSE, OrderEnum.State.NEW));
        assertThrows(PlatformException.class,
                () -> OrderStateMachine.assertTransit(OrderEnum.State.SUCCESS, OrderEnum.State.CLOSE));
    }

    /**
     * SKU 子单: 主单同步链与退款关单均合法
     */
    @Test
    void skuOrderChainAndRefundCloseShouldPass() {
        assertTrue(SkuOrderStateMachine.canTransit(OrderEnum.State.NEW, OrderEnum.State.MEMBER_WAIT_PAY));
        assertTrue(SkuOrderStateMachine.canTransit(OrderEnum.State.CHANNEL_WAIT_PAY, OrderEnum.State.SENDING));
        assertTrue(SkuOrderStateMachine.canTransit(OrderEnum.State.WAIT_DELIVERY, OrderEnum.State.WAIT_RECEIVE));
        assertTrue(SkuOrderStateMachine.canTransit(OrderEnum.State.WAIT_DELIVERY, OrderEnum.State.CLOSE));
        assertTrue(SkuOrderStateMachine.canTransit(OrderEnum.State.WAIT_RECEIVE, OrderEnum.State.CLOSE));
        assertEquals(OrderEnum.State.CLOSE,
                SkuOrderStateMachine.next(OrderEnum.State.DOWN_RECEIVE, SkuOrderStateMachine.Event.REFUND_CLOSE));
    }

    /**
     * SKU 子单: 已完成不可售后、终态锁定
     */
    @Test
    void skuOrderIllegalTransitionsShouldReject() {
        assertFalse(SkuOrderStateMachine.canTransit(OrderEnum.State.SUCCESS, OrderEnum.State.CLOSE));
        assertFalse(SkuOrderStateMachine.canTransit(OrderEnum.State.SUCCESS, OrderEnum.State.SENDING));
        assertThrows(PlatformException.class,
                () -> SkuOrderStateMachine.assertTransit(OrderEnum.State.CLOSE, OrderEnum.State.WAIT_DELIVERY));
    }

    /**
     * 售后: 仅退款审核直通退款中, 同态审核放行
     */
    @Test
    void refundAuditPathsShouldPass() {
        assertEquals(RefundEnum.State.MONEY_ING,
                RefundStateMachine.next(RefundEnum.State.CHANNEL_WAIT, RefundStateMachine.Event.AGREE_MONEY));
        assertEquals(RefundEnum.State.SUPPLIER_WAIT,
                RefundStateMachine.next(RefundEnum.State.CHANNEL_WAIT, RefundStateMachine.Event.AGREE_TO_SUPPLIER));
        assertEquals(RefundEnum.State.FREIGHT_WAIT,
                RefundStateMachine.next(RefundEnum.State.SUPPLIER_WAIT, RefundStateMachine.Event.AGREE_TO_FREIGHT));
        assertTrue(RefundStateMachine.canTransit(RefundEnum.State.SUPPLIER_WAIT, RefundEnum.State.SUPPLIER_WAIT));
        assertTrue(RefundStateMachine.isInitial(RefundEnum.State.CHANNEL_WAIT));
    }

    /**
     * 售后: 退货物流链、平台介入、准终态仍可关闭
     */
    @Test
    void refundLogisticsAndPlatformPathsShouldPass() {
        assertTrue(RefundStateMachine.canTransit(RefundEnum.State.FREIGHT_WAIT, RefundEnum.State.RECEIVE_WAIT));
        assertTrue(RefundStateMachine.canTransit(RefundEnum.State.RECEIVE_WAIT, RefundEnum.State.MONEY_ING));
        assertTrue(RefundStateMachine.canTransit(RefundEnum.State.RECEIVE_WAIT, RefundEnum.State.REFUSE));
        assertTrue(RefundStateMachine.canTransit(RefundEnum.State.MONEY_ING, RefundEnum.State.SUCCESS));
        assertTrue(RefundStateMachine.canTransit(RefundEnum.State.PLATFORM_ING, RefundEnum.State.MONEY_ING));
        assertTrue(RefundStateMachine.canTransit(RefundEnum.State.REFUSE, RefundEnum.State.CLOSE));
        assertTrue(RefundStateMachine.canTransit(RefundEnum.State.REFUSE, RefundEnum.State.PLATFORM_ING));
    }

    /**
     * 售后: 真终态锁定, 非法回退拒绝
     */
    @Test
    void refundIllegalTransitionsShouldReject() {
        assertTrue(RefundStateMachine.isTerminal(RefundEnum.State.SUCCESS));
        assertTrue(RefundStateMachine.isTerminal(RefundEnum.State.CLOSE));
        assertFalse(RefundStateMachine.isTerminal(RefundEnum.State.REFUSE));
        assertFalse(RefundStateMachine.canTransit(RefundEnum.State.SUCCESS, RefundEnum.State.MONEY_ING));
        assertFalse(RefundStateMachine.canTransit(RefundEnum.State.CLOSE, RefundEnum.State.CHANNEL_WAIT));
        assertFalse(RefundStateMachine.canTransit(RefundEnum.State.MONEY_ING, RefundEnum.State.CHANNEL_WAIT));
        assertThrows(PlatformException.class,
                () -> RefundStateMachine.assertTransit(RefundEnum.State.SUCCESS, RefundEnum.State.REFUSE));
    }

    /**
     * 非法转移异常消息需带双方状态, 便于线上排障
     */
    @Test
    void illegalTransitionMessageShouldContainStates() {
        PlatformException exception = assertThrows(PlatformException.class,
                () -> OrderStateMachine.assertTransit(OrderEnum.State.SUCCESS, OrderEnum.State.SENDING));
        assertTrue(exception.getMessage().contains("已完成"));
        assertTrue(exception.getMessage().contains("派发中"));
    }
}
