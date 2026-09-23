package com.newzkl.platform.base.biz.market.facade;


import com.newzkl.platform.base.biz.market.facade.model.ChannelGoodsRecordVO;
import com.newzkl.platform.base.biz.market.facade.model.UpDownReq;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsRandomRpcRes;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;

import java.util.List;
import java.util.Map;

public interface StoreGoodsFacade {
    void upDownEvent(UpDownReq event);

	List<Long> getDistributedGoodsIdList(Long channelId);

    List<StoreGoodsDetailRpcVO> listByIdList(List<Long> idList);

    /**
     * 按 SKU 查铺货明细 (渠道商 + 门店 + skuId 唯一定位一条 SKU 级铺货)
     *
     * @param channelId 渠道商ID
     * @param storeId 门店ID
     * @param skuId skuId
     * @return 铺货明细, 不存在返回 null; 当前仅基础字段 (供 biz-order 再来一单取铺货ID),
     *         spu/sku 富化字段不做, 需要时参照 {@link #listByIdList} 补
     */
    StoreGoodsDetailRpcVO selectBySkuId(Long channelId, Long storeId, Long skuId);

    /**
     * 按门店列表随机取 N 条铺货商品
     *
     * <p>对等旧 {@code IDistributionRpcFacade#queryRandomDistributionByStoreIdList}, 供跨域渲染门店商品卡</p>
     *
     * @param storeIdList 门店ID列表
     * @param limitNum 每门店取几条
     * @return 门店ID到铺货商品列表的映射, 无数据返回空映射
     */
    Map<Long, List<StoreGoodsRandomRpcRes>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, Integer limitNum);

    /**
     * 批量查询商品的已上架铺货记录明细（供下游按商品展开在售来源）
     *
     * @param spuIds 商品 ID 列表
     * @param limit  返回条数上限，超过 200 按 200 处理
     * @return 铺货记录明细，按商品 ID 升序、同商品内按售价升序；无记录返回空列表
     */
    List<ChannelGoodsRecordVO> listListedRecords(List<Long> spuIds, Integer limit);
}
