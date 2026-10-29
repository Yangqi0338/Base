package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import java.util.List;
import java.util.Map;

/**
 * 选品跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface DistributionApi {

    /**
     * 商品下架时联动门店铺货
     *
     * <p>把已上架/已下架的门店铺货行统一置为平台下架态; 待上架、平台门店下架等状态保持原样</p>
     *
     * @param spuIdList 商品ID列表
     */
    void down(List<Long> spuIdList);

    /**
     * 平台重新上架时恢复门店铺货
     *
     * <p>仅把 {@code PLATFORM_UNLISTED}(平台下架)恢复为 {@code UNLISTED}(下架态),
     * <b>不直接置 {@code LISTED}</b>, 不替渠道商上架; 不覆盖 {@code PENDING_LISTING}、
     * {@code PLATFORM_STORE_UNLISTED} 等状态。已恢复(已是下架态)的门店铺货行按条件不命中,
     * 重复调用幂等。</p>
     *
     * @param spuIdList 商品ID列表, 空列表直接返回
     */
    void up(List<Long> spuIdList);

    /**
     * 按商品刷新门店铺货采购价快照
     *
     * <p>平台改采购价后调用, 把该商品全部铺货行的 {@code supplier_price} 同步为新采购价</p>
     *
     * @param spuId 商品主键
     */
    void refreshSnapshot(Long spuId);

    /**
     * 已铺货商品id列表
     */
    List<Long> getDistributedGoodsIdList(Long channelId);

    /**
     * 按渠道商汇总 SPU 店铺行销量
     *
     * @param channelId 渠道商账号ID
     * @param spuIds    SPU 主键集合
     * @return spuId → 销量合计; 无命中不落键
     */
    Map<Long, Integer> channelSpuSellNum(Long channelId, List<Long> spuIds);

}
