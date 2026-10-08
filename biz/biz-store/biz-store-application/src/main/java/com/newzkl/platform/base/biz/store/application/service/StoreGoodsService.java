package com.newzkl.platform.base.biz.store.application.service;

import com.newzkl.platform.base.biz.store.model.res.distribution.DistributionGoodsDetailRes;

public interface StoreGoodsService {
    DistributionGoodsDetailRes getDistributionGoodsDetail(Long accountId, Long goodsId);
}
