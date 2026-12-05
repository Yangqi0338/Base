package com.newzkl.platform.base.common.ddd.spi;

import com.newzkl.platform.base.common.ddd.facade.GoodsSalesSummary;

import java.util.Collection;
import java.util.Map;

/**
 * 商品销量提供方(公共反向扩展点)
 *
 * <p>销量事实由统计侧能力承载, 业务域只在使用处按一批商品批量取数。契约放公共域是因为多个业务域
 * (铺货/选品/商品)都要用, 避免业务域之间互相依赖; 实现由外部能力模块装配, 未装配时调用方跳过回填而不是报错</p>
 */
public interface GoodsSalesProvider {

    /**
     * 按商品批量取累计销量(平台口径, 不区分售卖主体)
     *
     * @param spuIds 商品(SPU)主键集合
     * @return 商品主键 → 累计销量(件); 无成交的商品不出现在 Map 中, 永不为 null
     */
    Map<Long, Integer> queryGoodsSales(Collection<Long> spuIds);

    /**
     * 按渠道商批量取商品累计销量
     *
     * @param channelId 渠道商账号
     * @param spuIds    商品(SPU)主键集合
     * @return 商品主键 → 累计销量(件); 无成交的商品不出现在 Map 中, 永不为 null
     */
    Map<Long, Integer> queryChannelGoodsSales(Long channelId, Collection<Long> spuIds);

    /**
     * 按市场批量取商品的销量与销售额(市场为归属维度, 商品跨市场重复计)
     *
     * @param marketIds 市场主键集合
     * @return 市场主键 → 该市场的销量与销售额汇总; 无成交的市场不出现在 Map 中, 永不为 null
     */
    Map<Long, GoodsSalesSummary> queryMarketGoodsSales(Collection<Long> marketIds);
}