package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.biz.store.model.vo.DistributionGoodsInfoVO;

import java.util.List;

/**
 * 商品市场查询出站端口
 */
public interface MarketApi {

    /**
     * 按渠道商当前选品范围查询铺货商品
     *
     * @param channelId 渠道商账号ID
     * @param spuId SPU主键
     * @return SPU及SKU铺货快照, 来源失效时返回空列表
     */
    List<DistributionGoodsInfoVO> queryGoodsDistribution(Long channelId, Long spuId);
}
