package com.newzkl.platform.base.biz.market.facade;


import com.newzkl.platform.base.biz.market.facade.model.ChannelGoodsRecordVO;
import com.newzkl.platform.base.biz.market.facade.model.UpDownReq;
import com.newzkl.platform.base.common.ddd.facade.DistributionRandomRpcVO;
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
    Map<Long, List<DistributionRandomRpcVO>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, Integer limitNum);

    /**
     * 批量查询处于已上架状态的商品 ID
     *
     * <p>口径与 App 端商品列表一致: 商品级铺货记录且已上架</p>
     *
     * @param spuIds 商品 ID 列表，超过 200 个由实现内部分批
     * @return 入参中已上架的商品 ID，未上架的不出现
     */
    List<Long> listListedSpuIds(List<Long> spuIds);

    /**
     * 批量查询商品的已上架铺货记录明细（供下游按商品展开在售来源）
     *
     * @param spuIds 商品 ID 列表
     * @param limit  返回条数上限，超过 200 按 200 处理
     * @return 铺货记录明细，按商品 ID 升序、同商品内按售价升序；无记录返回空列表
     */
    List<ChannelGoodsRecordVO> listListedRecords(List<Long> spuIds, Integer limit);

    /**
     * 游标分页取有铺货记录的商品 ID（供下游全量对齐使用）
     *
     * <p>按商品 ID 升序翻页；不过滤逻辑删除，已删除铺货的商品仍会被返回，
     * 使下游能对历史残留数据做纠正</p>
     *
     * @param lastGoodsId 上一页最后一个商品 ID，首页传 0
     * @param size        单页条数，超过 200 按 200 处理
     * @return 商品 ID 列表，无更多数据返回空列表
     */
    List<Long> pageGoodsIdsWithDistribution(Long lastGoodsId, Integer size);
}
