package com.newzkl.platform.base.biz.store.application.service;

import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;

public interface StoreGoodsService {
    DistributionGoodsDetailRes getDistributionGoodsDetail(Long accountId, Long goodsId, Long activityId);

    /**
     * 按主键查铺货行 (不存在返回 null)
     *
     * @param id 铺货记录主键(商品级行或 SKU 行)
     * @return 铺货行数据
     */
    StoreGoodsDTO storeGoodsById(Long id);
}
