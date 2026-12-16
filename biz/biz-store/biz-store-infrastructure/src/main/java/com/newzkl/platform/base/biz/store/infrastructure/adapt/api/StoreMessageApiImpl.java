package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.model.event.StoreOpenedEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 门店消息出站端口实现
 */
@Slf4j
@Component
public class StoreMessageApiImpl implements StoreMessageApi {

    @Override
    public void publishStoreOpened(Long storeId, Long channelId) {
        StoreOpenedEvent event = new StoreOpenedEvent(storeId, channelId, LocalDateTime.now());
        MQUtil.send(MQ.Tag.STORE_OPENED, event);
        log.info("门店开业事件已投递 tag={} storeId={} channelId={}", MQ.Tag.STORE_OPENED, storeId, channelId);
    }
}
