package com.newzkl.platform.base.biz.order.domain.statemachine;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 售后单（{@code refund}）状态机。
 *
 * <p>职责: 定义售后状态全集、业务事件与合法转移矩阵, 为 Repository 层售后状态写入提供统一判定。
 * 与订单/SKU 状态机相互独立, 不共享代码。</p>
 *
 * <p>转移口径来源(Base 现行调用点):</p>
 * <ul>
 *     <li>申请: 消费者申请 -> {@code CHANNEL_WAIT}; 渠道商代申请 -> {@code SUPPLIER_WAIT}</li>
 *     <li>审核: {@code RefundDomainImpl#refuseAudit / #agreeAuditV2}</li>
 *     <li>退货物流: {@code #submitRefundFreight / #confirmRefundFreight / #refuseRefundFreight}</li>
 *     <li>退款到账: {@code #sellAfterRefundNotify}</li>
 *     <li>平台介入: {@code #applyPlatform / #platformExecute}</li>
 *     <li>撤销与超时: {@code #stopAudit}、{@code OrderTaskJobHandler#refundOrderClose}</li>
 * </ul>
 *
 * <p>终态口径: {@code SUCCESS}、{@code CLOSE} 为真终态; {@code REFUSE} 为准终态,
 * 仍允许申请平台介入或超时关闭。{@code PLATFORM_WAIT} 为枚举预留态, 现行无写入点。</p>
 *
 * @author KC
 */
public final class RefundStateMachine {

    /**
     * 售后状态全集
     */
    private static final Set<RefundEnum.State> STATES =
            Collections.unmodifiableSet(EnumSet.allOf(RefundEnum.State.class));

    /**
     * 当前状态 -> 允许的目标状态集合
     */
    private static final Map<RefundEnum.State, Set<RefundEnum.State>> TRANSITIONS;

    /**
     * 当前状态 -> (业务事件 -> 目标状态)
     */
    private static final Map<RefundEnum.State, Map<Event, RefundEnum.State>> EVENT_TRANSITIONS;

    static {
        EnumMap<RefundEnum.State, Set<RefundEnum.State>> transitions = new EnumMap<>(RefundEnum.State.class);
        // 待渠道商审核: 同意仅退款 / 转供应商审核(退货退款) / 转待寄回(供应商直审) / 驳回 / 平台介入 / 撤销售后
        transitions.put(RefundEnum.State.CHANNEL_WAIT, targets(
                RefundEnum.State.SUPPLIER_WAIT, RefundEnum.State.FREIGHT_WAIT, RefundEnum.State.MONEY_ING,
                RefundEnum.State.REFUSE, RefundEnum.State.PLATFORM_ING, RefundEnum.State.CLOSE));
        // 待供应商审核: 同意仅退款 / 转待寄回 / 驳回 / 平台介入 / 撤销
        transitions.put(RefundEnum.State.SUPPLIER_WAIT, targets(
                RefundEnum.State.FREIGHT_WAIT, RefundEnum.State.MONEY_ING,
                RefundEnum.State.REFUSE, RefundEnum.State.PLATFORM_ING, RefundEnum.State.CLOSE));
        // 待提交物流: 买家寄回 -> 待确认收货; 平台介入; 超时/撤销关闭
        transitions.put(RefundEnum.State.FREIGHT_WAIT, targets(
                RefundEnum.State.RECEIVE_WAIT, RefundEnum.State.PLATFORM_ING, RefundEnum.State.CLOSE));
        // 待确认收货: 确认收货 -> 退款中; 拒绝收货 -> 已拒绝; 平台介入; 撤销
        transitions.put(RefundEnum.State.RECEIVE_WAIT, targets(
                RefundEnum.State.MONEY_ING, RefundEnum.State.REFUSE,
                RefundEnum.State.PLATFORM_ING, RefundEnum.State.CLOSE));
        // 预留态: 仅保留平台介入与关单出边
        transitions.put(RefundEnum.State.PLATFORM_WAIT, targets(
                RefundEnum.State.PLATFORM_ING, RefundEnum.State.CLOSE));
        // 平台介入中: 裁决通过 -> 退款中; 驳回 -> 已拒绝; 撤销
        transitions.put(RefundEnum.State.PLATFORM_ING, targets(
                RefundEnum.State.MONEY_ING, RefundEnum.State.REFUSE, RefundEnum.State.CLOSE));
        // 退款中: 到账 -> 已完成; 退款失败/介入驳回 -> 已拒绝; 撤销
        transitions.put(RefundEnum.State.MONEY_ING, targets(
                RefundEnum.State.SUCCESS, RefundEnum.State.REFUSE, RefundEnum.State.CLOSE));
        // 准终态: 仍可平台介入或超时关闭
        transitions.put(RefundEnum.State.REFUSE, targets(
                RefundEnum.State.PLATFORM_ING, RefundEnum.State.CLOSE));
        // 真终态
        transitions.put(RefundEnum.State.SUCCESS, targets());
        transitions.put(RefundEnum.State.CLOSE, targets());
        TRANSITIONS = Collections.unmodifiableMap(transitions);

        EnumMap<RefundEnum.State, Map<Event, RefundEnum.State>> events = new EnumMap<>(RefundEnum.State.class);
        event(events, RefundEnum.State.CHANNEL_WAIT, Event.AGREE_MONEY, RefundEnum.State.MONEY_ING);
        event(events, RefundEnum.State.CHANNEL_WAIT, Event.AGREE_TO_SUPPLIER, RefundEnum.State.SUPPLIER_WAIT);
        event(events, RefundEnum.State.CHANNEL_WAIT, Event.AGREE_TO_FREIGHT, RefundEnum.State.FREIGHT_WAIT);
        event(events, RefundEnum.State.CHANNEL_WAIT, Event.REFUSE_AUDIT, RefundEnum.State.REFUSE);
        event(events, RefundEnum.State.CHANNEL_WAIT, Event.APPLY_PLATFORM, RefundEnum.State.PLATFORM_ING);
        event(events, RefundEnum.State.CHANNEL_WAIT, Event.CANCEL, RefundEnum.State.CLOSE);

        event(events, RefundEnum.State.SUPPLIER_WAIT, Event.AGREE_MONEY, RefundEnum.State.MONEY_ING);
        event(events, RefundEnum.State.SUPPLIER_WAIT, Event.AGREE_TO_FREIGHT, RefundEnum.State.FREIGHT_WAIT);
        event(events, RefundEnum.State.SUPPLIER_WAIT, Event.REFUSE_AUDIT, RefundEnum.State.REFUSE);
        event(events, RefundEnum.State.SUPPLIER_WAIT, Event.APPLY_PLATFORM, RefundEnum.State.PLATFORM_ING);
        event(events, RefundEnum.State.SUPPLIER_WAIT, Event.CANCEL, RefundEnum.State.CLOSE);

        event(events, RefundEnum.State.FREIGHT_WAIT, Event.SUBMIT_FREIGHT, RefundEnum.State.RECEIVE_WAIT);
        event(events, RefundEnum.State.FREIGHT_WAIT, Event.APPLY_PLATFORM, RefundEnum.State.PLATFORM_ING);
        event(events, RefundEnum.State.FREIGHT_WAIT, Event.TIMEOUT_CLOSE, RefundEnum.State.CLOSE);
        event(events, RefundEnum.State.FREIGHT_WAIT, Event.CANCEL, RefundEnum.State.CLOSE);

        event(events, RefundEnum.State.RECEIVE_WAIT, Event.CONFIRM_RECEIVE, RefundEnum.State.MONEY_ING);
        event(events, RefundEnum.State.RECEIVE_WAIT, Event.REFUSE_RECEIPT, RefundEnum.State.REFUSE);
        event(events, RefundEnum.State.RECEIVE_WAIT, Event.APPLY_PLATFORM, RefundEnum.State.PLATFORM_ING);
        event(events, RefundEnum.State.RECEIVE_WAIT, Event.CANCEL, RefundEnum.State.CLOSE);

        event(events, RefundEnum.State.PLATFORM_WAIT, Event.APPLY_PLATFORM, RefundEnum.State.PLATFORM_ING);
        event(events, RefundEnum.State.PLATFORM_WAIT, Event.CANCEL, RefundEnum.State.CLOSE);

        event(events, RefundEnum.State.PLATFORM_ING, Event.PLATFORM_PASS, RefundEnum.State.MONEY_ING);
        event(events, RefundEnum.State.PLATFORM_ING, Event.PLATFORM_REJECT, RefundEnum.State.REFUSE);
        event(events, RefundEnum.State.PLATFORM_ING, Event.CANCEL, RefundEnum.State.CLOSE);

        event(events, RefundEnum.State.MONEY_ING, Event.REFUND_ARRIVED, RefundEnum.State.SUCCESS);
        event(events, RefundEnum.State.MONEY_ING, Event.PLATFORM_REJECT, RefundEnum.State.REFUSE);
        event(events, RefundEnum.State.MONEY_ING, Event.CANCEL, RefundEnum.State.CLOSE);

        event(events, RefundEnum.State.REFUSE, Event.APPLY_PLATFORM, RefundEnum.State.PLATFORM_ING);
        event(events, RefundEnum.State.REFUSE, Event.TIMEOUT_CLOSE, RefundEnum.State.CLOSE);
        event(events, RefundEnum.State.REFUSE, Event.CANCEL, RefundEnum.State.CLOSE);
        EVENT_TRANSITIONS = Collections.unmodifiableMap(events);

        verify();
    }

    /**
     * 工具类, 禁止实例化
     */
    private RefundStateMachine() {
    }

    /**
     * 售后业务事件
     */
    public enum Event {
        /** 消费者申请售后: 初始化 CHANNEL_WAIT */
        APPLY_MEMBER(1, "消费者申请售后"),
        /** 渠道商代申请售后: 初始化 SUPPLIER_WAIT */
        APPLY_CHANNEL(2, "渠道商代申请售后"),
        /** 同意仅退款: -> MONEY_ING */
        AGREE_MONEY(3, "同意仅退款"),
        /** 同意退货退款转供应商审核: -> SUPPLIER_WAIT */
        AGREE_TO_SUPPLIER(4, "同意退货退款转供应商审核"),
        /** 同意退货退款转待寄回: -> FREIGHT_WAIT */
        AGREE_TO_FREIGHT(5, "同意退货退款转待寄回"),
        /** 审核驳回: -> REFUSE */
        REFUSE_AUDIT(6, "审核驳回"),
        /** 买家寄回: -> RECEIVE_WAIT */
        SUBMIT_FREIGHT(7, "买家寄回"),
        /** 确认收货: -> MONEY_ING */
        CONFIRM_RECEIVE(8, "确认收货"),
        /** 拒绝收货: -> REFUSE */
        REFUSE_RECEIPT(9, "拒绝收货"),
        /** 退款到账: -> SUCCESS */
        REFUND_ARRIVED(10, "退款到账"),
        /** 申请平台介入: -> PLATFORM_ING */
        APPLY_PLATFORM(11, "申请平台介入"),
        /** 平台裁决通过: -> MONEY_ING */
        PLATFORM_PASS(12, "平台裁决通过"),
        /** 平台裁决驳回: -> REFUSE */
        PLATFORM_REJECT(13, "平台裁决驳回"),
        /** 撤销售后: -> CLOSE */
        CANCEL(14, "撤销售后"),
        /** 超时自动关闭: -> CLOSE */
        TIMEOUT_CLOSE(15, "超时自动关闭");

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
     * 是否为售后状态机已知状态
     *
     * @param state 待判定状态
     * @return true=已知
     */
    public static boolean isKnownState(RefundEnum.State state) {
        return state != null && STATES.contains(state);
    }

    /**
     * 是否为初始态(申请落地态)
     *
     * @param state 待判定状态
     * @return true=初始态
     */
    public static boolean isInitial(RefundEnum.State state) {
        return state == RefundEnum.State.CHANNEL_WAIT || state == RefundEnum.State.SUPPLIER_WAIT;
    }

    /**
     * 是否为终态(不可再流转)
     *
     * @param state 待判定状态
     * @return true=真终态
     */
    public static boolean isTerminal(RefundEnum.State state) {
        return state == RefundEnum.State.SUCCESS || state == RefundEnum.State.CLOSE;
    }

    /**
     * 取当前状态允许的目标状态集合
     *
     * @param from 当前状态, 可为 null
     * @return 不可变目标集合
     */
    public static Set<RefundEnum.State> allowedTargets(RefundEnum.State from) {
        if (from == null) {
            return Collections.emptySet();
        }
        return TRANSITIONS.getOrDefault(from, Collections.emptySet());
    }

    /**
     * 判定状态转移是否合法
     *
     * <p>放行口径: {@code from == null} 表示调用方不限源状态, 仅校验目标态;
     * {@code from == to} 视为幂等(如外部商品审核回写同态), 放行。</p>
     *
     * @param from 当前状态, 可为 null
     * @param to   目标状态
     * @return true=合法
     */
    public static boolean canTransit(RefundEnum.State from, RefundEnum.State to) {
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
    public static void assertTransit(RefundEnum.State from, RefundEnum.State to) {
        assertTarget(to);
        if (canTransit(from, to)) {
            return;
        }
        throw new PlatformException(BaseErrorCode.CUSTOM,
                String.format("售后状态非法流转: %s -> %s", desc(from), desc(to)));
    }

    /**
     * 仅校验目标状态是否属于售后状态机状态集
     *
     * @param to 目标状态
     * @throws PlatformException 目标状态为空或未知
     */
    public static void assertTarget(RefundEnum.State to) {
        if (!isKnownState(to)) {
            throw new PlatformException(BaseErrorCode.CUSTOM,
                    "售后状态非法: 目标状态为空或未知" + (to == null ? "" : "(" + to.getCode() + ")"));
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
    public static RefundEnum.State next(RefundEnum.State from, Event event) {
        if (from == null || event == null) {
            throw new PlatformException(BaseErrorCode.CUSTOM, "售后状态推导失败: 状态或事件为空");
        }
        Map<Event, RefundEnum.State> events = EVENT_TRANSITIONS.get(from);
        RefundEnum.State to = events == null ? null : events.get(event);
        if (to == null) {
            throw new PlatformException(BaseErrorCode.CUSTOM,
                    String.format("售后状态推导失败: %s 不支持事件[%s]", desc(from), event.getDesc()));
        }
        return to;
    }

    /**
     * 状态可读描述, 供异常与日志使用
     *
     * @param state 状态
     * @return 描述文本
     */
    public static String desc(RefundEnum.State state) {
        return state == null ? "任意态" : state.getValue() + "(" + state.getCode() + ")";
    }

    /**
     * 构造不可变目标集合
     *
     * @param states 目标状态
     * @return 不可变集合
     */
    private static Set<RefundEnum.State> targets(RefundEnum.State... states) {
        if (states.length == 0) {
            return Collections.emptySet();
        }
        EnumSet<RefundEnum.State> set = EnumSet.noneOf(RefundEnum.State.class);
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
    private static void event(Map<RefundEnum.State, Map<Event, RefundEnum.State>> table,
                              RefundEnum.State from, Event event, RefundEnum.State to) {
        table.computeIfAbsent(from, key -> new EnumMap<>(Event.class)).put(event, to);
    }

    /**
     * 静态自检: 事件表每条转移必须落在状态转移表内
     */
    private static void verify() {
        EVENT_TRANSITIONS.forEach((from, events) -> events.forEach((event, to) -> {
            if (!allowedTargets(from).contains(to)) {
                throw new IllegalStateException("售后状态机事件表与转移表不一致: "
                        + desc(from) + " --" + event.getDesc() + "--> " + desc(to));
            }
        }));
    }
}
