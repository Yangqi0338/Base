package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.NotifyApi;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service()
public class NotifyApiImpl implements NotifyApi {

    @Override
    public void orderPaySuccess(AccountEnum.Identity identity, Long orderId, Money amount, Long channelId, LocalDateTime occurredAt) {
        GoodsPaySuccessEvent event = new GoodsPaySuccessEvent();
        event.setIdentity(identity);
        event.setOrderId(orderId);
        event.setAmount(amount);
        event.setChannelId(channelId);
        event.setOccurredAt(occurredAt);
        MQUtil.send(MQ.Tag.GOODS_ORDER_PAY_SUCCESS, event);
    }
}
