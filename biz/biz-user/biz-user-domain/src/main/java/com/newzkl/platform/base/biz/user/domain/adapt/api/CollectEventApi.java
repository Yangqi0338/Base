package com.newzkl.platform.base.biz.user.domain.adapt.api;

import com.newzkl.platform.base.biz.user.model.event.GoodsCollectEvent;

/**
 * 收藏业务事件出站端口
 *
 * <p>领域/应用层只依赖本端口发布收藏事实, 不感知 MQ 与消费端统计口径</p>
 *
 * @author noah
 */
public interface CollectEventApi {

    /**
     * 发布门店商品收藏成功事件
     *
     * <p>仅在新建收藏记录成功后调用, 取消收藏/删除不发布; 投递失败不阻断收藏主流程</p>
     *
     * @param event 收藏事件负载(含归属门店/渠道商与收藏时间)
     */
    void publishCollect(GoodsCollectEvent event);
}
