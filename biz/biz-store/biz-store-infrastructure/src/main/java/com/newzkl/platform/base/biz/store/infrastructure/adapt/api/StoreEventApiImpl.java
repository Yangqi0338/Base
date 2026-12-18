package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreEventApi;
import com.newzkl.platform.base.biz.store.model.event.GoodsDistributionEvent;
import com.newzkl.platform.base.biz.store.model.event.StoreOpenedEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;

/**
 * 门店事件发布实现
 */
@Slf4j
@Component
public class StoreEventApiImpl implements StoreEventApi {

    @Override
    public void opened(Long storeId, LocalDateTime occurredAt) {
        StoreOpenedEvent event = new StoreOpenedEvent();
        event.setStoreId(storeId);
        event.setOccurredAt(occurredAt);
        MQUtil.send(MQ.Tag.STORE_ENTER, event);
    }

    @Override
    public void goodsDistributed(Long distributionId, Long channelId, LocalDateTime occurredAt) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // 事务内注册提交后投递: 选品落库回滚则不投递, 免落存证 WAIT 空挂
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendGoodsDistributed(distributionId, channelId, occurredAt);
                }
            });
            return;
        }
        sendGoodsDistributed(distributionId, channelId, occurredAt);
    }

    /**
     * 投递渠道商选品事件 (投递异常不阻断已提交业务, 存证缺失由该业务无 WAIT 记录可见)
     */
    private void sendGoodsDistributed(Long distributionId, Long channelId, LocalDateTime occurredAt) {
        try {
            MQUtil.send(MQ.Tag.GOODS_DISTRIBUTION_EVENT, new GoodsDistributionEvent(distributionId, channelId, occurredAt));
            log.info("渠道商选品事件已投递 tag={} distributionId={} channelId={}",
                    MQ.Tag.GOODS_DISTRIBUTION_EVENT, distributionId, channelId);
        } catch (Exception e) {
            log.error("渠道商选品事件投递失败, distributionId : {}, channelId : {}", distributionId, channelId, e);
        }
    }
}
