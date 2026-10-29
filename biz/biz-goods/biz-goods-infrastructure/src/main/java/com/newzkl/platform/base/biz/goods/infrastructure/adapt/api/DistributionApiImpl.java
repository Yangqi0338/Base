package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;

import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.DistributedGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.SpuIdRpcReq;
import com.newzkl.platform.base.biz.store.facade.model.UpDownReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 铺货能力出站端口实现
 *
 * @author KC
 */
@Slf4j
@Service
public class DistributionApiImpl implements DistributionApi {

    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    @Override
    public void down(List<Long> spuIdList) {
        UpDownReq upDownReq = new UpDownReq();
        upDownReq.setSpuIdList(spuIdList);
        upDownReq.setEnable(SpuEnum.State.PLATFORM_DOWN);
        storeGoodsFacade.upDownEvent(upDownReq);
        log.debug("[goods][distribution] 商品平台下架通知完成 count={}", spuIdList == null ? 0 : spuIdList.size());
    }

    /**
     * {@inheritDoc}
     *
     * <p>传 {@link SpuEnum.State#SALE} 表示商品重新在售, 门店侧只解除平台下架禁售
     * ({@code PLATFORM_UNLISTED → UNLISTED}), 由渠道商自行上架</p>
     */
    @Override
    public void up(List<Long> spuIdList) {
        UpDownReq upDownReq = new UpDownReq();
        upDownReq.setSpuIdList(spuIdList);
        upDownReq.setEnable(SpuEnum.State.SALE);
        storeGoodsFacade.upDownEvent(upDownReq);
        log.debug("[goods][distribution] 商品上架通知完成 count={}", spuIdList == null ? 0 : spuIdList.size());
    }

    @Override
    public void refreshSnapshot(Long spuId) {
        if (spuId == null) {
            return;
        }
        storeGoodsFacade.refreshSnapshot(SpuIdRpcReq.of(spuId));
        log.debug("[goods][distribution] 铺货采购价快照刷新完成 spuId={}", spuId);
    }

    @Override
    public List<Long> getDistributedGoodsIdList(Long channelId) {
        List<Long> goodsIdList = storeGoodsFacade.getDistributedGoodsIdList(DistributedGoodsRpcQuery.of(channelId));
        log.debug("[goods][distribution] 渠道商铺货商品查询完成 channelId={} count={}",
                channelId, goodsIdList == null ? 0 : goodsIdList.size());
        return goodsIdList;
    }

    @Override
    public Map<Long, Integer> channelSpuSellNum(Long channelId, List<Long> spuIds) {
        Map<Long, Integer> sellNumMap = storeGoodsFacade.queryChannelSpuSellNum(
                ChannelGoodsRpcQuery.of(channelId, spuIds));
        if (sellNumMap == null) {
            log.warn("[goods][distribution] 渠道商品销量为空 channelId={} spuCount={}",
                    channelId, spuIds == null ? 0 : spuIds.size());
            return new HashMap<>();
        }
        log.debug("[goods][distribution] 渠道商品销量查询完成 channelId={} count={}", channelId, sellNumMap.size());
        return sellNumMap;
    }
}
