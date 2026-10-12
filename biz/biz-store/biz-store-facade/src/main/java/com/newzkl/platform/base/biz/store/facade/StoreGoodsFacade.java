package com.newzkl.platform.base.biz.store.facade;


import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRecordVO;
import com.newzkl.platform.base.biz.store.facade.model.UpDownReq;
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

    /**
     * 过滤出目标渠道商尚未铺货的商品id子集(SPU 级判重, 供 useStyle 选品先算扣位数量)
     *
     * @param channelId   目标渠道商账号ID
     * @param goodsIdList 候选商品id集合
     * @return 未铺货的商品id子集, 恒非 null
     */
    List<Long> filterNotDistributedGoodsIds(Long channelId, List<Long> goodsIdList);

    /**
     * 普通样式选品，沿用常规铺货语义；商品位由调用方扣减。
     *
     * @param channelId 目标渠道商账号ID
     * @param goodsIdList 商品ID集合
     */
    void selectStyleGoods(Long channelId, List<Long> goodsIdList);

    /**
     * 样板店商品复制上架(slug 71 useStyle 选品, 语义参照旧 batchCopyDistribution, 直接上架)
     *
     * @param modelShopChannelId 样板店所属渠道商账号ID
     * @param channelId          目标渠道商账号ID
     * @param goodsIdList        商品id集合(内部会再过滤目标已有铺货)
     * @return 实际新增条数(SPU+SKU 行数)
     */
    int syncModelShopGoods(Long modelShopChannelId, Long channelId, List<Long> goodsIdList);

    List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIdList);

    Long queryGoodsIdById(Long id, Long channelId);

    void cancelSelected(Long goodsId, Long channelId);
}
