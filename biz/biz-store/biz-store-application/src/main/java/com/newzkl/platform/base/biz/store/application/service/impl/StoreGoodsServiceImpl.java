package com.newzkl.platform.base.biz.store.application.service.impl;

import com.newzkl.platform.base.biz.store.application.service.StoreGoodsTagService;
import java.util.List;
import com.newzkl.platform.base.biz.store.application.service.StoreGoodsService;
import com.newzkl.platform.base.biz.store.domain.adapt.api.CciAwardApi;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.CciAwardVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class StoreGoodsServiceImpl implements StoreGoodsService {

    @Autowired
    private StoreGoodsDomain storeGoodsDomain;
    @Autowired
    private StoreGoodsTagService tagService;
    @Autowired
    private CciAwardApi cciAwardApi;

    @Override
    public DistributionGoodsDetailRes getDistributionGoodsDetail(Long accountId, Long goodsId, Long activityId) {
        DistributionGoodsDetailRes detail = storeGoodsDomain.getDistributionGoodsDetail(accountId, goodsId);
        Long spuId = detail.getSpuId();
        if (spuId != null) {
            detail.setTags(tagService.current(List.of(spuId)).getOrDefault(spuId, List.of()));
        }
        //活动ID原样回显, 未传时保持 null
        detail.setActivityId(activityId);
        fillCciAward(detail, goodsId, activityId);

        //填充商品视频
//        detail.setVideoList(TransferUtils.transfers(shortVideoFacade.getVideoBySpuId(goodsId), DistributionGoodsDetailRes.VideoVO::new));
        return detail;
    }

    /**
     * 回填 CCI 与佣金 (金豆余额) 展示奖励金额
     *
     * <p>请求未带活动ID不处理两个金额字段; 活动奖励取数失败只记日志不阻断详情</p>
     *
     * @param detail 铺货商品详情
     * @param goodsId 商品ID
     * @param activityId 活动ID, 可空
     */
    private void fillCciAward(DistributionGoodsDetailRes detail, Long goodsId, Long activityId) {
        if (activityId == null) {
            return;
        }
        try {
            CciAwardVO award = cciAwardApi.cciAward(activityId, detail.getSpuId(), detail.getSellPrice());
            if (award != null && award.isUsable()) {
                detail.setCciAmount(award.getCciAmount());
                detail.setCommissionAmount(award.getCommissionAmount());
            }
        } catch (Exception e) {
            log.warn("[store] 铺货详情活动奖励取数失败, CCI/佣金留空: goodsId={}, activityId={}", goodsId, activityId, e);
        }
    }

    @Override
    public StoreGoodsDTO storeGoodsById(Long id) {
        return storeGoodsDomain.findById(id);
    }
}
