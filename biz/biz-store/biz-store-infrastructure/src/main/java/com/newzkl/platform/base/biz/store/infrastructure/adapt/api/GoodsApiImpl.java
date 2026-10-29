package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.CategoryIdRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuIdRpcQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/** 商品出站端口实现。 */
@Component("storeGoodsApi")
public class GoodsApiImpl implements GoodsApi {

    @RpcReference
    private ISpuFacade spuFacade;

    @Override
    public ApiSpuVO spu(Long goodsId) {
        if (goodsId == null) {
            return null;
        }
        SpuQuery query = new SpuQuery();
        query.setId(goodsId);
        List<ApiSpuVO> result = spuFacade.spu(query);
        return CollUtil.getFirst(result);
    }

    @Override
    public List<ApiSkuVO> skuList(Long goodsId) {
        if (goodsId == null) {
            return List.of();
        }
        SkuQuery query = new SkuQuery();
        query.setSpuId(goodsId);
        return spuFacade.skuVOList(query);
    }

    @Override
    public List<ApiSpuVO> spuList(List<Long> goodsIds) {
        return CollUtil.isEmpty(goodsIds) ? List.of() : spuFacade.spuListByIds(SpuIdRpcQuery.of(goodsIds));
    }

    @Override
    public List<ApiSkuVO> skuListBySpuIds(List<Long> goodsIds) {
        if (CollUtil.isEmpty(goodsIds)) {
            return List.of();
        }
        SkuQuery query = new SkuQuery();
        query.setSpuIdList(goodsIds);
        return spuFacade.skuVOList(query);
    }

    @Override
    public List<Long> categoryIdListWithDescendants(List<Long> categoryIdList) {
        if (categoryIdList == null) {
            return List.of();
        }
        return spuFacade.categoryIdListWithDescendants(CategoryIdRpcQuery.of(categoryIdList));
    }
}
