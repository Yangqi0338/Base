package com.newzkl.platform.base.biz.market.facade;


import com.newzkl.platform.base.biz.market.facade.model.UpDownReq;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;

import java.util.List;

public interface StoreGoodsFacade {
    void upDownEvent(UpDownReq event);

	List<Long> getDistributedGoodsIdList(Long channelId);

    List<StoreGoodsDetailRpcVO> listByIdList(List<Long> idList);

    /**
     * 按 SKU 查铺货明细 (渠道商 + 门店 + skuId 唯一定位一条 SKU 级铺货)
     *
     * @param channelId 渠道商ID
     * @param storeId 门店ID
     * @param skuId skuId
     * @return 铺货明细, 不存在返回 null; 当前仅基础字段 (供 biz-order 再来一单取铺货ID),
     *         spu/sku 富化字段不做, 需要时参照 {@link #listByIdList} 补
     */
    StoreGoodsDetailRpcVO selectBySkuId(Long channelId, Long storeId, Long skuId);
}
