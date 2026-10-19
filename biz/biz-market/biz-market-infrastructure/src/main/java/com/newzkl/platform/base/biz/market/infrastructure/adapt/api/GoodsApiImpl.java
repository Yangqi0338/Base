package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品出站端口实现（调用 biz-goods 域）
 *
 * @author KC
 */
@Slf4j
@Component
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
        List<ApiSpuVO> list = spuFacade.spu(query);
        return (list != null && !list.isEmpty()) ? list.get(0) : null;
    }

    @Override
    public List<ApiSkuVO> skuList(Long goodsId) {
        if (goodsId == null) {
            return new ArrayList<>();
        }
        SkuQuery query = new SkuQuery();
        query.setSpuId(goodsId);
        return spuFacade.skuVOList(query);
    }

    @Override
    public List<ApiSpuVO> spuList(List<Long> goodsIdList) {
        if (goodsIdList == null || goodsIdList.isEmpty()) {
            return new ArrayList<>();
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(goodsIdList);
        return spuFacade.spu(query);
    }

    @Override
    public List<ApiSpuVO> spuListByIds(List<Long> goodsIdList) {
        if (goodsIdList == null || goodsIdList.isEmpty()) {
            return new ArrayList<>();
        }
        return spuFacade.spuListByIds(com.newzkl.platform.base.biz.goods.facade.model.SpuIdRpcQuery.of(goodsIdList));
    }

    @Override
    public List<ApiSpuVO> spuQuery(SpuQuery spuQuery) {
        if (spuQuery == null) {
            return new ArrayList<>();
        }
        return spuFacade.spu(spuQuery);
    }

    @Override
    public Page<ApiSpuVO> spuPage(SpuQuery spuQuery) {
        if (spuQuery == null) {
            return new Page<>();
        }
        return spuFacade.spuPage(spuQuery);
    }

    @Override
    public List<ApiSkuVO> skuListByIds(List<Long> skuIdList) {
        if (skuIdList == null || skuIdList.isEmpty()) {
            return new ArrayList<>();
        }
        SkuQuery query = new SkuQuery();
        query.setIdList(skuIdList);
        return spuFacade.skuVOList(query);
    }
}
