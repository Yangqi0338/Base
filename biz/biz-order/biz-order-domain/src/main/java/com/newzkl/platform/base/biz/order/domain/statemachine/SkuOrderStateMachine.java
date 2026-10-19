package com.newzkl.platform.base.biz.order.domain.statemachine;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * SKU 子单（{@code sku_order}）状态机。
 *
 * <p>职责: 定义 SKU 子单状态全集与合法转移矩阵, 为 Repository 层 SKU 状态写入提供统一判定。
 * 与主单状态机相互独立, 不共享代码, 以便两侧后续各自演进。</p>
 *
 * <p>状态取值沿用 {@link OrderEnum.State}({@code sku_order.order_state} 与 {@code order.order_state} 同域),
 * 不新建枚举、不改表结构。主单状态批量同步时, 子单随主单同步推进
 * (见 {@code OrderDomainImpl#batchUpdateOrderState})。</p>
 *
 * <p>差异口径: 子单无独立"售后中"状态(售后数量落 {@code refunding_count}),
 * 全额退款直接关单; 已完成({@code SUCCESS})子单不可售后, 视为终态。</p>
 *
 * @author KC
 */
public final class SkuOrderStateMachine {

    /**
     * SKU 子单状态全集
     */
    private static final Set<OrderEnum.State> STATES =
            Collections.unmodifiableSet(EnumSet.allOf(OrderEnum.State.class));

    /**
     * 当前状态 -> 允许的目标状态集合
     */
    private static final Map<OrderEnum.State, Set<OrderEnum.State>> TRANSITIONS;

    /**
     * 当前状态 -> (业务事件 -> 目标状态)
     */
    private static final Map<OrderEnum.State, Map<Event, OrderEnum.State>> EVENT_TRANSITIONS;

    static {
        EnumMap<OrderEnum.State, Set<OrderEnum.State>> transitions = new EnumMap<>(OrderEnum.State.class);
        transitions.put(OrderEnum.State.NEW, targets(OrderEnum.State.MEMBER_WAIT_PAY, OrderEnum.State.CLOSE));
        transitions.put(OrderEnum.State.MEMBER_WAIT_PAY,
                targets(OrderEnum.State.CHANNEL_WAIT_PAY, OrderEnum.State.CLOSE));
        transitions.put(OrderEnum.State.CHANNEL_WAIT_PAY,
                targets(OrderEnum.State.SENDING, OrderEnum.State.CLOSE));
        transitions.put(OrderEnum.State.SENDING,
                targets(OrderEnum.State.WAIT_DELIVERY, OrderEnum.State.CLOSE));
        transitions.put(OrderEnum.State.WAIT_DELIVERY,
                targets(OrderEnum.State.WAIT_RECEIVE, OrderEnum.State.CLOSE));
        transitions.put(OrderEnum.State.WAIT_RECEIVE,
                targets(OrderEnum.State.DOWN_RECEIVE, OrderEnum.State.CLOSE));
        transitions.put(OrderEnum.State.DOWN_RECEIVE,
                targets(OrderEnum.State.SUCCESS, OrderEnum.State.CLOSE));
        transitions.put(OrderEnum.State.SUCCESS, targets());
        transitions.put(OrderEnum.State.CLOSE, targets());
        // 预留态: 子单当前不写入, 保留关单兜底
        transitions.put(OrderEnum.State.REFUNDING, targets(OrderEnum.State.CLOSE));
        TRANSITIONS = Collections.unmodifiableMap(transitions);

        EnumMap<OrderEnum.State, Map<Event, OrderEnum.State>> events = new EnumMap<>(OrderEnum.State.class);
        event(events, OrderEnum.State.NEW, Event.SUBMIT, OrderEnum.State.MEMBER_WAIT_PAY);
        event(events, OrderEnum.State.NEW, Event.CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.NEW, Event.REFUND_CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.MEMBER_WAIT_PAY, Event.MEMBER_PAY, OrderEnum.State.CHANNEL_WAIT_PAY);
        event(events, OrderEnum.State.MEMBER_WAIT_PAY, Event.CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.MEMBER_WAIT_PAY, Event.REFUND_CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.CHANNEL_WAIT_PAY, Event.CHANNEL_PAY, OrderEnum.State.SENDING);
        event(events, OrderEnum.State.CHANNEL_WAIT_PAY, Event.CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.CHANNEL_WAIT_PAY, Event.REFUND_CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.SENDING, Event.DISPATCH, OrderEnum.State.WAIT_DELIVERY);
        event(events, OrderEnum.State.SENDING, Event.CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.SENDING, Event.REFUND_CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.WAIT_DELIVERY, Event.DELIVER, OrderEnum.State.WAIT_RECEIVE);
        event(events, OrderEnum.State.WAIT_DELIVERY, Event.CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.WAIT_DELIVERY, Event.REFUND_CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.WAIT_RECEIVE, Event.RECEIVE, OrderEnum.State.DOWN_RECEIVE);
        event(events, OrderEnum.State.WAIT_RECEIVE, Event.CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.WAIT_RECEIVE, Event.REFUND_CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.DOWN_RECEIVE, Event.COMPLETE, OrderEnum.State.SUCCESS);
        event(events, OrderEnum.State.DOWN_RECEIVE, Event.CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.DOWN_RECEIVE, Event.REFUND_CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.REFUNDING, Event.CLOSE, OrderEnum.State.CLOSE);
        event(events, OrderEnum.State.REFUNDING, Event.REFUND_CLOSE, OrderEnum.State.CLOSE);
        EVENT_TRANSITIONS = Collections.unmodifiableMap(events);

        verify();
    }

    /**
     * 工具类, 禁止实例化
     */
    private SkuOrderStateMachine() {
    }

    /**
     * SKU 子单业务事件
     */
    public enum Event {
        /** 提交订单(随主单): NEW -> MEMBER_WAIT_PAY */
        SUBMIT(1, "提交订单"),
        /** C 端付款(随主单): MEMBER_WAIT_PAY -> CHANNEL_WAIT_PAY */
        MEMBER_PAY(2, "C端付款"),
        /** 渠道商付款(随主单): CHANNEL_WAIT_PAY -> SENDING */
        CHANNEL_PAY(3, "渠道商付款"),
        /** 派发: SENDING -> WAIT_DELIVERY */
        DISPATCH(4, "派发"),
        /** 发货: WAIT_DELIVERY -> WAIT_RECEIVE */
        DELIVER(5, "发货"),
        /** 收货: WAIT_RECEIVE -> DOWN_RECEIVE */
        RECEIVE(6, "收货"),
        /** 完成: DOWN_RECEIVE -> SUCCESS */
        COMPLETE(7, "完成"),
        /** 主单取消联动关单: 非终态 -> CLOSE */
        CLOSE(8, "主单取消关单"),
        /** 退款通过全额关闭: 非终态 -> CLOSE */
        REFUND_CLOSE(9, "退款全额关闭");

        /**
         * 事件编码
         */
        private final int code;
        /**
         * 事件描述
         */
        private final String desc;

        Event(int code, String desc) {
            this.code = code;
            this.desc = desc;
        }

        /**
         * 取事件编码
         *
         * @return 事件编码
         */
        public int getCode() {
            return code;
        }

        /**
         * 取事件描述
         *
         * @return 事件描述
         */
        public String getDesc() {
            return desc;
        }
    }

    /**
     * 是否为 SKU 子单状态机已知状态
     *
     * @param state 待判定状态
     * @return true=已知
     */
    public static boolean isKnownState(OrderEnum.State state) {
        return state != null && STATES.contains(state);
    }

    /**
     * 是否为初始态(子单落库态)
     *
     * @param state 待判定状态
     * @return true=初始态
     */
    public static boolean isInitial(OrderEnum.State state) {
        return state == OrderEnum.State.NEW;
    }

    /**
     * 是否为终态(不可再流转)
     *
     * @param state 待判定状态
     * @return true=终态
     */
    public static boolean isTerminal(OrderEnum.State state) {
        return state == OrderEnum.State.SUCCESS || state == OrderEnum.State.CLOSE;
    }

    /**
     * 取当前状态允许的目标状态集合
     *
     * @param from 当前状态, 可为 null
     * @return 不可变目标集合
     */
    public static Set<OrderEnum.State> allowedTargets(OrderEnum.State from) {
        if (from == null) {
            return Collections.emptySet();
        }
        return TRANSITIONS.getOrDefault(from, Collections.emptySet());
    }

    /**
     * 判定状态转移是否合法
     *
     * <p>放行口径: {@code from == null} 表示调用方不限源状态, 仅校验目标态;
     * {@code from == to} 视为幂等, 放行。</p>
     *
     * @param from 当前状态, 可为 null
     * @param to   目标状态
     * @return true=合法
     */
    public static boolean canTransit(OrderEnum.State from, OrderEnum.State to) {
        if (!isKnownState(to)) {
            return false;
        }
        if (from == null || from == to) {
            return true;
        }
        return allowedTargets(from).contains(to);
    }

    /**
     * 校验状态转移, 非法即抛业务异常
     *
     * @param from 当前状态, 可为 null
     * @param to   目标状态
     * @throws PlatformException 状态未知或转移非法
     */
    public static void assertTransit(OrderEnum.State from, OrderEnum.State to) {
        assertTarget(to);
        if (canTransit(from, to)) {
            return;
        }
        throw new PlatformException(BaseErrorCode.CUSTOM,
                String.format("SKU订单状态非法流转: %s -> %s", desc(from), desc(to)));
    }

    /**
     * 仅校验目标状态是否属于 SKU 子单状态机状态集
     *
     * <p>用于条件 SQL(如全额退款关单)等拿不到源状态的写入场景。</p>
     *
     * @param to 目标状态
     * @throws PlatformException 目标状态为空或未知
     */
    public static void assertTarget(OrderEnum.State to) {
        if (!isKnownState(to)) {
            throw new PlatformException(BaseErrorCode.CUSTOM,
                    "SKU订单状态非法: 目标状态为空或未知" + (to == null ? "" : "(" + to.getCode() + ")"));
        }
    }

    /**
     * 按业务事件推导目标状态
     *
     * @param from  当前状态
     * @param event 业务事件
     * @return 目标状态
     * @throws PlatformException 当前状态不支持该事件
     */
    public static OrderEnum.State next(OrderEnum.State from, Event event) {
        if (from == null || event == null) {
            throw new PlatformException(BaseErrorCode.CUSTOM, "SKU订单状态推导失败: 状态或事件为空");
        }
        Map<Event, OrderEnum.State> events = EVENT_TRANSITIONS.get(from);
        OrderEnum.State to = events == null ? null : events.get(event);
        if (to == null) {
            throw new PlatformException(BaseErrorCode.CUSTOM,
                    String.format("SKU订单状态推导失败: %s 不支持事件[%s]", desc(from), event.getDesc()));
        }
        return to;
    }

    /**
     * 状态可读描述, 供异常与日志使用
     *
     * @param state 状态
     * @return 描述文本
     */
    public static String desc(OrderEnum.State state) {
        return state == null ? "任意态" : state.getValue() + "(" + state.getCode() + ")";
    }

    /**
     * 构造不可变目标集合
     *
     * @param states 目标状态
     * @return 不可变集合
     */
    private static Set<OrderEnum.State> targets(OrderEnum.State... states) {
        if (states.length == 0) {
            return Collections.emptySet();
        }
        EnumSet<OrderEnum.State> set = EnumSet.noneOf(OrderEnum.State.class);
        Collections.addAll(set, states);
        return Collections.unmodifiableSet(set);
    }

    /**
     * 登记一条事件转移
     *
     * @param table 事件表
     * @param from  当前状态
     * @param event 业务事件
     * @param to    目标状态
     */
    private static void event(Map<OrderEnum.State, Map<Event, OrderEnum.State>> table,
                              OrderEnum.State from, Event event, OrderEnum.State to) {
        table.computeIfAbsent(from, key -> new EnumMap<>(Event.class)).put(event, to);
    }

    /**
     * 静态自检: 事件表每条转移必须落在状态转移表内
     */
    private static void verify() {
        EVENT_TRANSITIONS.forEach((from, events) -> events.forEach((event, to) -> {
            if (!allowedTargets(from).contains(to)) {
                throw new IllegalStateException("SKU订单状态机事件表与转移表不一致: "
                        + desc(from) + " --" + event.getDesc() + "--> " + desc(to));
            }
        }));
    }
}
