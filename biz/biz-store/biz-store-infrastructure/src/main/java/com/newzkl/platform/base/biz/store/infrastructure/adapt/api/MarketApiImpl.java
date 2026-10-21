package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.facade.GoodsDistributionFacade;
import com.newzkl.platform.base.biz.market.facade.model.GoodsDistributionRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.GoodsDistributionVO;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.model.vo.DistributionGoodsInfoVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品市场查询出站端口实现
 */
@Component
public class MarketApiImpl implements MarketApi {

    @RpcReference
    private GoodsDistributionFacade goodsDistributionFacade;

    @Override
    public List<DistributionGoodsInfoVO> queryGoodsDistribution(Long channelId, Long spuId) {
        GoodsDistributionVO distribution = goodsDistributionFacade.queryGoodsDistribution(
                GoodsDistributionRpcQuery.of(channelId, spuId));
        if (distribution == null || distribution.getSpu() == null) {
            return List.of();
        }
        List<DistributionGoodsInfoVO> result = new ArrayList<>();
        result.add(toInfo(distribution.getSpu(), distribution.getMarketId(), 0L, null));
        List<ApiSkuVO> skuList = distribution.getSkuList() == null ? List.of() : distribution.getSkuList();
        for (ApiSkuVO sku : skuList) {
            result.add(toInfo(distribution.getSpu(), distribution.getMarketId(), sku.getId(), sku));
        }
        return result;
    }

    private DistributionGoodsInfoVO toInfo(ApiSpuVO spu, Long marketId, Long skuId, ApiSkuVO sku) {
        DistributionGoodsInfoVO info = new DistributionGoodsInfoVO();
        info.setName(spu.getName());
        info.setImg(spu.getImg());
        info.setTitle(spu.getTitle());
        info.setDeliverTimeType(spu.getDeliverTimeType());
        info.setMaxDeliverDay(spu.getMaxDeliverDay());
        info.setSpuId(spu.getId());
        info.setSkuId(skuId);
        info.setCategoryId(spu.getCategoryId());
        info.setMarketId(marketId);
        info.setSellPrice(sku == null ? spu.getSalePrice() : sku.getSalePrice());
        info.setUnitPrice(sku == null ? spu.getUnitPrice() : sku.getUnitPrice());
        info.setSource(StoreGoodsEnum.Source.GOODS_DISTRIBUTION);
        return info;
    }
}
