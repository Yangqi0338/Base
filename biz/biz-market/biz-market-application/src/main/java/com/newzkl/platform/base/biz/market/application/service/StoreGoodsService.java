package com.newzkl.platform.base.biz.market.application.service;

import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsDetailRes;

public interface StoreGoodsService {
    DistributionGoodsDetailRes getDistributionGoodsDetail(Long accountId, Long goodsId);
}
