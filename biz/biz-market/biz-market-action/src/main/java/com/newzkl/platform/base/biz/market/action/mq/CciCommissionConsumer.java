package com.newzkl.platform.base.biz.market.action.mq;

import com.newzkl.platform.base.biz.market.domain.cci.service.CciCommissionDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * CCI 分佣发放消费者 (支付完成节点)
 *
 * <p>消费 {@code GOODS_ORDER_PAY_SUCCESS}: 以 PAY_FINISH 结算节点触发分佣发放,
 * 领域侧比对订单快照结算节点, 仅快照为 PAY_FINISH (含存量空值兜底) 的订单真正入账
 * (普通单/活动缺失/无奖励静默跳过, 入账失败记录留待下次消费补偿); 抛出异常交框架重试</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.CCI_COMMISSION_MESSAGE, tag = MQ.Tag.GOODS_ORDER_PAY_SUCCESS)
public class CciCommissionConsumer extends AbstractMessageMQPushConsumer<GoodsPaySuccessEvent> {

    @Autowired
    private CciCommissionDomain cciCommissionDomain;

    @Override
    public void remoteProcess(GoodsPaySuccessEvent message, Map<String, Object> extMap) {
        if (message == null || message.getOrderId() == null) {
            log.warn("[market][cci-commission] 支付成功事件缺少订单ID, 跳过分佣发放");
            return;
        }
        int count = cciCommissionDomain.grantCommissionsForNode(message.getOrderId(),
                CciActivityEnum.SettleNode.PAY_FINISH);
        log.info("[market][cci-commission] 支付完成节点分佣处理完成, orderId={}, recordCount={}",
                message.getOrderId(), count);
    }
}
