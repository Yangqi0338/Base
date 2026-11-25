package com.newzkl.platform.base.biz.market.action.mq;

import com.newzkl.platform.base.biz.market.domain.cci.service.CciCommissionDomain;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateRecordRPC;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * CCI 分佣发放消费者 (收货/交易完成节点)
 *
 * <p>消费订单状态变更事件 {@code ORDER_STATE_RECORD_EVENT}: 已收货(DOWN_RECEIVE)映射 RECEIVED 节点,
 * 交易完成(SUCCESS)映射 TRADE_FINISH 节点, 其余状态不触发; 领域侧比对订单快照结算节点后发放,
 * 其他状态变更事件到达时静默跳过, 抛出异常交框架重试</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.CCI_COMMISSION_STATE_MESSAGE, tag = MQ.Tag.ORDER_STATE_RECORD_EVENT)
public class CciCommissionStateNodeConsumer extends AbstractMessageMQPushConsumer<OrderStateRecordRPC> {

    /**
     * 订单状态 → 分佣结算节点映射
     * @ext 仅两个节点经订单状态事件驱动, 其余状态 (支付/结算) 走各自专属事件
     */
    private static final Map<OrderEnum.State, CciActivityEnum.SettleNode> STATE_NODES = Map.of(
            OrderEnum.State.DOWN_RECEIVE, CciActivityEnum.SettleNode.RECEIVED,
            OrderEnum.State.SUCCESS, CciActivityEnum.SettleNode.TRADE_FINISH);

    @Autowired
    private CciCommissionDomain cciCommissionDomain;

    @Override
    public void remoteProcess(OrderStateRecordRPC message, Map<String, Object> extMap) {
        if (message == null || message.getOrderId() == null) {
            log.warn("[market][cci-commission] 订单状态事件缺少订单ID, 跳过分佣发放");
            return;
        }
        CciActivityEnum.SettleNode node = STATE_NODES.get(message.getAfterOrderState());
        if (node == null) {
            return;
        }
        int count = cciCommissionDomain.grantCommissionsForNode(message.getOrderId(), node);
        log.info("[market][cci-commission] {} 节点分佣处理完成, orderNo={}, orderId={}, recordCount={}",
                node, message.getOrderNo(), message.getOrderId(), count);
    }
}
