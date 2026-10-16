package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.GoodsDistributionRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.GoodsDistributionVO;

/**
 * 渠道商铺货商品查询契约
 */
public interface GoodsDistributionFacade {

    /**
     * 按渠道商当前选品范围查询铺货商品及SKU
     *
     * @param query 渠道商和SPU主键
     * @return 商品不属于当前选品范围或不存在时返回null
     */
    GoodsDistributionVO queryGoodsDistribution(GoodsDistributionRpcQuery query);
}
