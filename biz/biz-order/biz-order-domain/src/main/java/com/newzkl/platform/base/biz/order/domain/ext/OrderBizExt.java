package com.newzkl.platform.base.biz.order.domain.ext;

import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;

/**
 * 订单业务扩展点 (outbound SPI)
 *
 * <p>Base 订单创建/取消/退款链路的通用挂点, 由活动插件实现并经 Spring 单 bean 装配
 * (入口未装配实现方时注入为 null, 前置校验跳过零影响)。
 * 三个挂点均为前置校验: 实现方自守卫 (普通单/无活动零影响), 校验失败抛业务异常拦截,
 * Base 不感知活动词汇也不消费返回值; 订单与活动的关联绑定不走这些链路,
 * 由实现方在支付成功回调事件里落关联数据</p>
 *
 * @author noah
 */
public interface OrderBizExt {

    /**
     * 预下单前校验 (创建订单挂点)
     *
     * <p>订单商品校验通过后、订单生成前调用 (Base 无门控全单透传, 实现方自守卫)。
     * 实现方按需校验 (活动可用性/商品圈品等), 不通过抛业务异常拦截, 校验通过直接放行</p>
     *
     * @param command 建单命令 (携订单商品铺货行)
     */
    void preCreateCheck(OrderCreateCommand command);

    /**
     * 取消订单前校验 (取消挂点)
     *
     * <p>取消状态校验通过后、订单关闭前调用 (Base 无门控全单透传, 实现方自守卫),
     * 会员侧与渠道商侧取消同口径。实现方按需校验 (活动售后限制等),
     * 不通过抛业务异常拦截, 通过直接放行</p>
     *
     * @param orderRes 订单聚合
     */
    void preCancelCheck(OrderRes orderRes);

    /**
     * 售后发起前校验 (退款挂点)
     *
     * <p>售后订单状态校验之后、SKU 售后信息查询前调用 (Base 无门控全单透传, 实现方自守卫);
     * 换货当前系统无售后类型, 挂点只覆盖仅退款/退货退款</p>
     *
     * @param orderRes 订单聚合
     * @param refundCommand 售后发起命令 (携售后类型)
     */
    void preRefundCheck(OrderRes orderRes, RefundCommand refundCommand);
}
