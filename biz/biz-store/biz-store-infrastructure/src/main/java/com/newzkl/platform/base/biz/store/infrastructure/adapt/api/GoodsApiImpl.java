package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.CategoryIdRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuRpcQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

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
        return spuFacade.spu(goodsId);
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
        if (CollUtil.isEmpty(goodsIds)) return List.of();
        SpuRpcQuery query = new SpuRpcQuery();
        query.setIdList(goodsIds);
        query.resetQueryList();
        return  spuFacade.spuPage(query).getRecords();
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

    @Override
    public List<Long> spuIdsByAccountIds(List<Long> accountIds) {
        if (CollUtil.isEmpty(accountIds)) {
            return List.of();
        }
        SpuRpcQuery query = new SpuRpcQuery();
        query.setAccountIdList(accountIds);
        // 不分页取全量, 与 spuList 同口径
        query.resetQueryList();
        return spuFacade.spuPage(query).getRecords().stream()
                .map(ApiSpuVO::getId)
                .filter(Objects::nonNull)
                .toList();
    }
}
