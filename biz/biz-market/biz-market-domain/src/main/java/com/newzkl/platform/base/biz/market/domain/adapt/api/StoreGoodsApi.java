package com.newzkl.platform.base.biz.market.domain.adapt.api;

import java.util.List;

/** 市场域调用门店域铺货能力的出站端口。 */
public interface StoreGoodsApi {

    List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIds);

    Long queryGoodsIdById(Long storeGoodsId, Long channelId);

    void cancelSelected(Long goodsId, Long channelId);

    List<Long> selectedChannelIds(Long spuId);
}
