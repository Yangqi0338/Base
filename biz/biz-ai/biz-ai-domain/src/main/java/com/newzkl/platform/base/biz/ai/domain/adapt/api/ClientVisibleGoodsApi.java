package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.visibility.SpuVisibility;

import java.util.List;
import java.util.Map;

/**
 * C 端商品可见性端口（biz-ai 对外部铺货与商品状态数据的出站依赖）
 *
 * @author KC
 */
public interface ClientVisibleGoodsApi {

    /**
     * 批量查询商品可见性开关
     *
     * <p>可见口径: 存在渠道商已上架铺货记录, 且商品自身未下架
     * 在售口径: 商品未被平台或供应商下架, 与铺货无关</p>
     *
     * @param spuIds 商品 ID 列表
     * @return 商品 ID 到可见性开关的映射, 查不到的商品不出现
     */
    Map<Long, SpuVisibility> queryVisibility(List<Long> spuIds);

    /**
     * 游标分页取有铺货记录的商品 ID（供全量回填与兜底对齐遍历）
     *
     * @param lastSpuId 上一页最后一个商品 ID, 首页传 0
     * @param size      单页条数
     * @return 商品 ID 列表, 无更多数据返回空列表
     */
    List<Long> pageStockedSpuIds(Long lastSpuId, Integer size);
}