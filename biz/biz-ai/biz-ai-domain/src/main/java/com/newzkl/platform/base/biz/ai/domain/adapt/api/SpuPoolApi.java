package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.List;

/**
 * 平台商品池端口（biz-ai 对商品池 ID 分页的出站依赖）
 *
 * <p>与铺货无关：选品池口径是平台审核通过的商品池，不由任何渠道商的上架状态决定</p>
 *
 * @author KC
 */
public interface SpuPoolApi {

    /**
     * 游标分页取审核通过的商品 ID
     *
     * @param lastSpuId 上一页最后一个商品 ID, 首页传 0
     * @param size      单页条数, 超过 200 按 200 处理
     * @return 商品 ID 列表, 无更多数据返回空列表
     */
    List<Long> pageSpuIds(Long lastSpuId, Integer size);
}