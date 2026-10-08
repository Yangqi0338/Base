package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;

import java.util.List;

/** 商品出站端口。 */
public interface GoodsApi {

    ApiSpuVO spu(Long goodsId);

    List<ApiSkuVO> skuList(Long goodsId);

    List<ApiSpuVO> spuList(List<Long> goodsIds);

    List<ApiSkuVO> skuListBySpuIds(List<Long> goodsIds);
}
