package com.newzkl.platform.base.biz.market.application.service.impl;

import com.newzkl.platform.base.biz.market.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.market.domain.distribution.StoreGoodsDomain;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsDetailRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class StoreGoodsServiceImpl implements StoreGoodsService {

    @Autowired
    private StoreGoodsDomain storeGoodsDomain;

    @Override
    public DistributionGoodsDetailRes getDistributionGoodsDetail(Long accountId, Long goodsId) {
        DistributionGoodsDetailRes detail = storeGoodsDomain.getDistributionGoodsDetail(accountId, goodsId);

        //填充商品视频
//        detail.setVideoList(TransferUtils.transfers(shortVideoFacade.getVideoBySpuId(goodsId), DistributionGoodsDetailRes.VideoVO::new));
        return detail;
    }
}
