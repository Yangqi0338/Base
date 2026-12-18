package com.newzkl.platform.base.biz.user.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.user.domain.adapt.api.CollectEventApi;
import com.newzkl.platform.base.biz.user.model.event.GoodsCollectEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@link CollectEventApi} 的基础设施实现
 *
 * <p>经本地消息表 outbox 投递, 事务回滚消息一并回滚, 不自建重试</p>
 *
 * @author noah
 */
@Slf4j
@Component("collectMessageApi")
public class CollectEventApiImpl implements CollectEventApi {

    @Override
    public void publishCollect(GoodsCollectEvent event) {
        MQUtil.send(MQ.Tag.GOODS_COLLECT, event);
        log.info("门店商品收藏事件已投递 tag={} collectId={} storeId={} channelId={}",
                MQ.Tag.GOODS_COLLECT, event.getCollectId(), event.getStoreId(), event.getChannelId());
    }
}
