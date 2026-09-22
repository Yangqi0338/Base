package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import java.util.List;

/**
 * C 端商品可见性端口（biz-ai 对外部铺货与商品状态数据的出站依赖）
 *
 * @author KC
 */
public interface ClientVisibleGoodsApi {

    /**
     * 批量查询对 C 端可见的商品 ID
     *
     * <p>可见口径: 存在渠道商已上架铺货记录, 且商品自身未下架</p>
     *
     * @param spuIds 商品 ID 列表
     * @return 入参中对 C 端可见的商品 ID, 不可见的不出现
     */
    List<Long> queryVisibleSpuIds(List<Long> spuIds);

    /**
     * 批量查询未被下架的商品 ID
     *
     * <p>在售口径: 商品未被平台或供应商下架, 与铺货无关</p>
     *
     * @param spuIds 商品 ID 列表
     * @return 入参中未被下架的商品 ID, 已下架的不出现
     */
    List<Long> querySaleableSpuIds(List<Long> spuIds);

    /**
     * 游标分页取有铺货记录的商品 ID（供全量回填与兜底对齐遍历）
     *
     * @param lastSpuId 上一页最后一个商品 ID, 首页传 0
     * @param size      单页条数
     * @return 商品 ID 列表, 无更多数据返回空列表
     */
    List<Long> pageStockedSpuIds(Long lastSpuId, Integer size);
}