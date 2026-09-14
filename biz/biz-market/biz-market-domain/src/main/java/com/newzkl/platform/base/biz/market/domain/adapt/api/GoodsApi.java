package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;

import java.util.List;

/**
 * 商品出站端口（market 域调用 goods 域）
 *
 * @author KC
 */
public interface GoodsApi {

    /**
     * 查询单个 SPU
     */
    ApiSpuVO spu(Long goodsId);

    /**
     * 查询 SPU 下的 SKU 列表
     */
    List<ApiSkuVO> skuList(Long goodsId);

    /**
     * 批量查询 SPU
     */
    List<ApiSpuVO> spuList(List<Long> goodsIdList);

    /**
     * 批量查询 SKU
     */
    List<ApiSkuVO> skuListByIds(List<Long> skuIdList);
}