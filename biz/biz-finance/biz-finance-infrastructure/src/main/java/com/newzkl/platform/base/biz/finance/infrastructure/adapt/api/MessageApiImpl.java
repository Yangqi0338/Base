package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.finance.model.event.ChannelIncomeEvent;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 消息发送出站端口实现
 *
 * <p>经 core-mq {@link MQUtil} 发送, domain 不感知具体 MQ 中间件</p>
 *
 * @author KC
 */
@Service
public class MessageApiImpl implements MessageApi {

    @Override
    public void publishChannelIncome(Long accountId, Long orderId, String settleOrderNo, Money amount,
                                     OrderEnum.OrderType orderType) {
        ChannelIncomeEvent event = new ChannelIncomeEvent(accountId, orderId, settleOrderNo, amount,
                orderType, LocalDateTime.now());
        MQUtil.send(MQ.Tag.FINANCE_CHANNEL_INCOME, event);
    }
}
