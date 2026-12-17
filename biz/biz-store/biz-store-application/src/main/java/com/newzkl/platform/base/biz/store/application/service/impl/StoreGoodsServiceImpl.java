package com.newzkl.platform.base.biz.store.application.service.impl;

import com.newzkl.platform.base.biz.store.application.service.StoreGoodsTagService;
import java.util.List;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class StoreGoodsServiceImpl implements StoreGoodsService {

    @Autowired
    private StoreGoodsDomain storeGoodsDomain;
    @Autowired
    private StoreGoodsTagService tagService;

    @Override
    public DistributionGoodsDetailRes getDistributionGoodsDetail(Long accountId, Long goodsId) {
        DistributionGoodsDetailRes detail = storeGoodsDomain.getDistributionGoodsDetail(accountId, goodsId);
        Long spuId = detail.getSpuId();
        if (spuId != null) {
            detail.setTags(tagService.current(List.of(spuId)).getOrDefault(spuId, List.of()));
        }

        //填充商品视频
//        detail.setVideoList(TransferUtils.transfers(shortVideoFacade.getVideoBySpuId(goodsId), DistributionGoodsDetailRes.VideoVO::new));
        return detail;
    }

    @Override
    public StoreGoodsDTO storeGoodsById(Long id) {
        return storeGoodsDomain.findById(id);
    }
}
