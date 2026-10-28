package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.NotifyApi;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderAggRpcRes;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderIdRpcQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotifyApiImpl implements NotifyApi {

    @RpcReference
    private OrderFacade orderFacade;

    @Override
    public void orderPaySuccess(Long orderId, Money amount, Long channelId, LocalDateTime occurredAt) {
        GoodsPaySuccessEvent event = buildPaySuccessEvent(orderId, amount, channelId, occurredAt);
        MQUtil.send(MQ.Tag.GOODS_ORDER_PAY_SUCCESS, event);
    }

    /**
     * 组装商品订单支付成功事件
     *
     * <p>携带订单商品行明细, 供商品域/铺货域按 SPU/门店累加销量</p>
     *
     * @param orderId    订单主键
     * @param amount     交易额
     * @param channelId  归属渠道商账号
     * @param occurredAt 支付成功时刻
     * @return 支付成功事件
     */
    GoodsPaySuccessEvent buildPaySuccessEvent(Long orderId, Money amount, Long channelId, LocalDateTime occurredAt) {
        GoodsPaySuccessEvent event = new GoodsPaySuccessEvent();
        event.setOrderId(orderId);
        event.setAmount(amount);
        event.setChannelId(channelId);
        event.setOccurredAt(occurredAt);
        if (orderId != null) {
            // 一次取整单聚合: 订单级门店 + 商品行; 事件仍只投影窄字段
            OrderAggRpcRes orderAgg = orderFacade.orderAggVO(OrderIdRpcQuery.of(List.of(orderId)));
            if (orderAgg != null) {
                event.setStoreId(orderAgg.getStoreId());
                event.setSkuOrderList(orderAgg.getSkuOrderList());
            }
        }
        return event;
    }
}
