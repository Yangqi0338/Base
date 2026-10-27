package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;

import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.DistributedGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.UpDownReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    }

    @Override
    public List<Long> getDistributedGoodsIdList(Long channelId) {
        return storeGoodsFacade.getDistributedGoodsIdList(DistributedGoodsRpcQuery.of(channelId));
    }

    @Override
    public Map<Long, Integer> channelSpuSellNum(Long channelId, List<Long> spuIds) {
        Map<Long, Integer> sellNumMap = storeGoodsFacade.queryChannelSpuSellNum(
                ChannelGoodsRpcQuery.of(channelId, spuIds));
        return sellNumMap == null ? new HashMap<>() : sellNumMap;
    }
}
