package com.newzkl.platform.base.biz.store.domain.storeGoods;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.distribution.ChannelGoodsRecordDTO;
import com.newzkl.platform.base.biz.store.model.dto.distribution.StateNotifyDTO;
import com.newzkl.platform.base.biz.store.model.dto.distribution.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.distribution.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.store.model.query.distribution.DistributionsPageQuery;
import com.newzkl.platform.base.biz.store.model.query.distribution.DistributionsQuery;
import com.newzkl.platform.base.biz.store.model.query.distribution.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.req.distribution.DistributionsBatchUpdateReq;
import com.newzkl.platform.base.biz.store.model.req.distribution.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.store.model.res.distribution.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.res.distribution.DistributionGoodsListRes;
import com.newzkl.platform.base.biz.store.model.vo.distribution.DistributionCategoryVO;
import com.newzkl.platform.base.biz.store.model.vo.distribution.DistributionGoodsListOPVO;
import com.newzkl.platform.base.biz.store.model.vo.distribution.DistributionRandomVO;
import com.newzkl.platform.base.biz.store.model.rpc.distribution.DistributionRandomRPCVO;
import com.newzkl.platform.base.common.ddd.facade.GoodsSellNumVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;

import java.util.List;
import java.util.Map;

/**
 * @author niu
 * @description: 铺货服务
 * @date 2024/4/2 11:09
 */
public interface StoreGoodsDomain {

    /**
     * 上下架通知
     */
    void upDownEvent(SpuEnum.State enable, List<Long> spuIdList);

    /**
     * 批量修改铺货
     */
    StateNotifyDTO batchUpdateDistributions(DistributionsBatchUpdateReq req);

    /**
     * 查询铺货列表-渠道商
     */
    Page<DistributionGoodsListRes> queryDistributionsChannel(DistributionsQuery req);

    /**
     * 查询铺货列表-总平台
     */
    Page<DistributionGoodsListOPVO> queryDistributionsOverallPlatform(DistributionsPageQuery query);

    /**
     * 根据skuId查询spuId
     */
    List<Long> getSpuIdsBySkuId(Long skuId);

    /**
     * 铺货
     */
    void goodsDistribution(Long channelId, Long goodsId, boolean proprietary);

    /**
     * 查询铺货商品信息集合
     */
    List<StoreGoodsDTO> getDistributionDetailList(Long channelId, Long goodsId, boolean isSpu);

    /**
     * 更新商品状态
     */
    void alterGoodsState(GoodsStateAlterReq req);

    /**
     * 删除铺货商品
     */
    void delGoods(Long goodsId);

    /**
     * 批量删除铺货商品
     */
    void batchDelGoods(List<Long> goodsIdList);

    /**
     * 铺货列表随机分页查询
     */
    Page<DistributionRandomVO> randomSelectedGoodsPage(DistributionRandomPageQuery query);

    /**
     * 获取铺货商品分类
     */
    List<DistributionCategoryVO> getDistributionGoodsCategory(Long storeId);

    /**
     * 推荐商品
     */
    void recommendationGoods(Long id);

    /**
     * 取消推荐商品
     */
    void cancelRecommendationGoods(Long id);

    /**
     * 平台门店上架
     * @param id 铺货ID
     */
    void platformStoreListed(Long id);

    /**
     * 平台门店下架
     * @param id 铺货ID
     */
    void platformStoreUnlisted(Long id);

    /**
     * 查询推荐铺货列表
     */
    List<DistributionGoodsDetailRes> queryRecommendationDistributions();

    /**
     * 查询推荐门店列表（每个门店销量最好的商品，按销量排序返回10个）
     */
    List<DistributionGoodsDetailRes> queryRecommendationStores();

    /**
     * 批量随机查询指定数量的门店下的铺货商品
     */
    Map<Long, List<DistributionRandomRPCVO>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, Integer limitNum);

    /**
     * 门店单个商品总销量 (sellNum + virtualSaleNum, 通用查询内存求和)
     */
    Integer getStoreGoodsTotalSellNum(Long distributionId);

    /**
     * 批量查询商品总销量 (sellNum + virtualSaleNum, 通用查询内存求和)
     */
    List<GoodsSellNumVO> queryGoodsSellNum(List<Long> distributionIds);

    /**
     * 门店总销量 (sellNum + virtualSaleNum, 通用查询内存求和)
     */
    Integer getStoreTotalSellNum(Long storeId);

    /**
     * 查询铺货表数据
     */
    StoreGoodsDTO queryDistributionsByCondition(StoreGoodsQuery query);

    /**
     * 根据id查询铺货信息
     */
    List<StoreGoodsDTO> getByIds(List<Long> ids);

    /**
     * 批量查询已上架铺货记录明细（未上架记录不返回）
     *
     * @param spuIds 商品 ID 列表
     * @param limit  返回条数上限
     * @return 铺货记录明细，按商品 ID 升序、同商品内按售价升序
     */
    List<ChannelGoodsRecordDTO> listListedRecords(List<Long> spuIds, Integer limit);

    DistributionGoodsDetailRes getDistributionGoodsDetail(Long accountId, Long goodsId);

    /**
     * 过滤出目标渠道商尚未铺货的商品id子集(SPU 级判重)
     *
     * @param channelId    目标渠道商账号ID
     * @param goodsIdList  候选商品id集合
     * @return 未铺货的商品id子集, 恒非 null
     */
    List<Long> filterNotDistributedGoodsIds(Long channelId, List<Long> goodsIdList);

    List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIdList);

    Long queryGoodsIdById(Long id, Long channelId);

    void cancelSelected(Long goodsId, Long channelId);

    /**
     * 样板店商品复制上架(slug 71 useStyle 选品)
     *
     * <p>语义参照 new-scm {@code batchCopyDistribution}: 从样板店渠道商铺货记录整行复制
     * goodsIdList 指定商品(SPU+SKU 级)给目标渠道商, goodsState 直接置上架;
     * 与旧版差异: 跳过目标已有的(不再先删后插), sellNum 归零不带旧销量;
     * store_goods 无 market_id 列, Source.MODEL_SHOP 来源标记仅留 DTO 不落库</p>
     *
     * @param modelShopChannelId 样板店所属渠道商账号ID
     * @param channelId          目标渠道商账号ID
     * @param goodsIdList        商品id集合(调用方应已过 {@link #filterNotDistributedGoodsIds})
     * @return 实际新增条数(SPU+SKU 行数)
     */
    int copyModelShopGoods(Long modelShopChannelId, Long channelId, List<Long> goodsIdList);
}
