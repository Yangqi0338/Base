package com.newzkl.platform.base.biz.user.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.DistributionRandomRpcVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;

import java.util.List;
import java.util.Map;

/**
 * 铺货出站端口(biz-user → biz-market)
 *
 * <p>按 biz 间调用规范: 端口落 domain {@code adapt/api}, 实现落 infrastructure
 * {@code adapt/api} 以 {@code @RpcReference} 调对端 {@code StoreGoodsFacade},
 * 单体 ↔ 微服务可切换。</p>
 *
 * <p>用途: 用户收藏(collect 快照回填 + list/page 实时富化)。对等旧
 * {@code @DubboReference IDistributionRpcFacade} 的 {@code selectById} / {@code listByIds}。</p>
 *
 * @author KC
 */
public interface StoreGoodsApi {

    /**
     * 按铺货ID查铺货详情(三表联查)
     *
     * @param storeGoodsId 铺货ID
     * @return 铺货详情, 不存在返回 null
     */
    StoreGoodsDetailRpcVO selectById(Long storeGoodsId);

    /**
     * 按铺货ID列表批量查铺货详情
     *
     * @param storeGoodsIdList 铺货ID列表
     * @return 铺货详情列表
     */
    List<StoreGoodsDetailRpcVO> listByIds(List<Long> storeGoodsIdList);

    /**
     * 按门店列表随机取 N 条铺货商品
     *
     * @param storeIdList 门店ID列表
     * @param limitNum 每门店取几条
     * @return 门店ID到铺货商品列表的映射, 无数据返回空映射
     */
    Map<Long, List<DistributionRandomRpcVO>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, Integer limitNum);
}
