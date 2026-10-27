package com.newzkl.platform.base.biz.store.action.mq;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 铺货支付成功销量累加消费者
 *
 * <p>消费 {@code GOODS_ORDER_PAY_SUCCESS}: 按 (storeId, spuId) 聚合订单商品行并累加
 * {@code store_goods.sell_num}, 只增不减; 退款不处理</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.STORE_GOODS_SELL_NUM_MESSAGE, tag = MQ.Tag.GOODS_ORDER_PAY_SUCCESS)
public class StoreGoodsPaySuccessSellNumConsumer extends AbstractMessageMQPushConsumer<GoodsPaySuccessEvent> {

    @Autowired
    private StoreGoodsDomain storeGoodsDomain;

    @Autowired
    private StoreDomain storeDomain;

    @Override
    public void remoteProcess(GoodsPaySuccessEvent message, Map<String, Object> extMap) {
        if (message == null || CollUtil.isEmpty(message.getSkuOrderList())) {
            log.warn("[store][sell-num] 支付成功事件缺少商品行, 跳过销量累加: orderId={}",
                    message == null ? null : message.getOrderId());
            return;
        }
        log.info("[store][sell-num] 支付成功销量累加, orderId={}, itemCount={}",
                message.getOrderId(), message.getSkuOrderList().size());
        if (message.getStoreId() == null) {
            log.warn("[store][sell-num] 支付成功事件缺少门店ID, 铺货销量不累加: orderId={}", message.getOrderId());
        }
        // 商品行来自 sku_order, 不持久化门店; 用消息级 storeId(一单一店)回填后按门店累加
        for (SkuOrderMessageVO item : message.getSkuOrderList()) {
            if (item != null && item.getStoreId() == null) {
                item.setStoreId(message.getStoreId());
            }
        }
        storeGoodsDomain.increaseSellNum(message.getSkuOrderList());
        storeDomain.increaseTotalSellNum(message.getSkuOrderList());
    }
}
