package com.newzkl.platform.base.biz.order.domain.ext;

import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;

/**
 * 订单创建活动扩展点 (outbound SPI)
 *
 * <p>Base 订单创建链路的通用挂点, 由活动插件实现并经 Spring 单 bean 装配
 * (入口未装配实现方时注入为 null, 前置校验跳过零影响)。
 * 仅前置校验一个挂点: 实现方自守卫 (普通单/无活动零影响), 校验失败抛业务异常拦截,
 * Base 不感知活动词汇也不消费返回值; 订单与活动的关联绑定不走创建链,
 * 由实现方在支付成功回调事件里落关联数据</p>
 *
 * @author noah
 */
public interface OrderCreateExt {

    /**
     * 预下单前校验
     *
     * <p>订单商品校验通过后、订单生成前调用 (Base 无门控全单透传, 实现方自守卫)。
     * 实现方按需校验 (活动可用性/商品圈品等), 通过抛业务异常拦截, 校验通过直接放行</p>
     *
     * @param command 建单命令 (携订单商品铺货行)
     */
    void preOrderCheck(OrderCreateCommand command);
}
