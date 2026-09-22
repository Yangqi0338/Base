package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsEventApi;
import com.newzkl.platform.base.biz.market.model.distribution.event.SpuListedChangeEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 铺货可见性变更事件端口实现（本地消息队列投递）
 *
 * @author KC
 */
@Slf4j
@Component
public class StoreGoodsEventApiImpl implements StoreGoodsEventApi {

    /**
     * 单条消息承载的商品上限，避免批量下架场景消息体过大
     */
    private static final int BATCH_SIZE = 200;

    @Override
    public void publishListedChange(List<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        List<Long> distinctList = spuIds.stream().distinct().toList();
        for (int i = 0; i < distinctList.size(); i += BATCH_SIZE) {
            List<Long> batch = distinctList.subList(i, Math.min(i + BATCH_SIZE, distinctList.size()));
            MQUtil.send(MQ.Tag.GOODS_SPU_LISTED_CHANGE,
                    new SpuListedChangeEvent(new ArrayList<>(batch), LocalDateTime.now()));
        }
        log.info("铺货可见性变更事件已投递 spuIdCount={}", distinctList.size());
    }
}