package com.newzkl.platform.base.biz.market.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.distribution.ChannelGoodsRecordDTO;
import com.newzkl.platform.base.biz.market.model.dto.distribution.StoreGoodsDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionsPageQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionsQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.StoreGoodsQuery;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsListRes;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionCategoryVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionGoodsInfoVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionGoodsListOPVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionRandomVO;
import com.newzkl.platform.base.common.ddd.facade.DistributionDetailVO;
import com.newzkl.platform.base.biz.market.model.rpc.distribution.DistributionRandomRPCVO;
import com.newzkl.platform.base.common.ddd.facade.GoodsSellNumVO;

import java.util.List;
import java.util.Map;

/**
 * @author niu
 * @description: 铺货数仓
 * @date 2024/4/2 14:40
 */
public interface StoreGoodsRepository {
    /**
     * 条件修改
     */
    int update(StoreGoodsDTO dto, StoreGoodsQuery query);

    /**
     * 批量修改铺货
     */
    void batchUpdateDistributions(List<StoreGoodsDTO> storeGoodsList);

    /**
     * 查询铺货列表-渠道商
     */
    Page<DistributionGoodsListRes> queryDistributionsChannel(DistributionsQuery req);

    /**
     * 查询铺货列表-总平台
     */
    Page<DistributionGoodsListOPVO> queryDistributionsOverallPlatform(DistributionsPageQuery query);

    /**
     * 查询铺货列表
     */
    List<StoreGoodsDTO> queryDistributionsList(StoreGoodsQuery query);

    /**
     * 查询铺货表数据
     */
    StoreGoodsDTO queryOneDistributions(StoreGoodsQuery query);

    /**
     * 根据skuId查询spuId
     */
    List<Long> getSpuIdsBySkuId(Long skuId);

    /**
     * 查询铺货商品信息
     */
    DistributionGoodsInfoVO queryGoodsDistribution(Long goodsId, boolean proprietary, Long channelId);

    /**
     * 查询铺货商品sku信息
     */
    List<DistributionGoodsInfoVO> queryGoodsDistributionSku(Long goodsId);

    void batchSave(List<StoreGoodsDTO> storeGoodsList);

    void delGoods(Long goodsId,Long accountId);

    /**
     * 按铺货记录主键查商品ID
     *
     * @param id        铺货记录ID
     * @param channelId 渠道商账号ID, 限定归属
     * @return 商品ID, 未命中返回 null
     */
    Long queryGoodsIdById(Long id, Long channelId);

    /**
     * 渠道商取消选品
     *
     * <p>按商品ID + 渠道商逻辑删除该商品的全部铺货记录(含SPU与SKU级), 无状态与销量限制</p>
     *
     * @param goodsId   商品ID
     * @param channelId 渠道商账号ID
     */
    void cancelSelected(Long goodsId, Long channelId);

    /**
     * 恢复逻辑删除的铺货商品
     *
     * @param goodsId   商品ID
     * @param accountId 渠道商账号ID
     */
    void recoverGoods(Long goodsId, Long accountId);

    /**
     * 统计可删除的铺货商品数量（下架/待上架且销量为0的商品级记录）
     */
    Long countDeletableGoods(List<Long> uniqueGoodsIdList, Long accountId);

    List<DistributionCategoryVO> getDistributionGoodsCategory(Long storeId);

    /**
     * 铺货列表随机分页查询
     */
    Page<DistributionRandomVO> randomSelectedGoodsPage(DistributionRandomPageQuery query);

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
     * 查询渠道商商品是否存在
     */
    Long queryChannelGoodsIsExist(Long goodsId, Long channelId, Long storeId);

    /**
     * 查询渠道商商品是否存在
     */
    Long queryChannelSkuIsExist(Long skuId, Long channelId, Long storeId);

    /**
     * 批量查询渠道商已铺货的商品id集合
     *
     * @param channelId 渠道商账号ID
     * @param goodsIds  候选商品id(spuId)集合
     * @return 在铺货表中存在记录的商品id集合, 恒非 null
     */
    List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIds);

    /**
     * 更新渠道商商品售价
     *
     * @param sellPrice 售价 (Money, 落库 BIGINT 分)
     */
    void alterChannelGoodsSellPrice(Long goodsId, Long channelId, Long storeId, Money sellPrice);

    /**
     * 更新渠道商sku售价
     *
     * @param sellPrice 售价 (Money, 落库 BIGINT 分)
     */
    void alterChannelSkuSellPrice(Long skuId, Long channelId, Long storeId, Money sellPrice);

    void increaseSellNum(Long id, Integer num);

    /**
     * 门店单个商品总销量（门店商品真实销量+商品的虚拟销量）
     */
    Integer getStoreGoodsTotalSellNum(Long distributionId);

    /**
     * 批量查询商品总销量
     */
    List<GoodsSellNumVO> queryGoodsSellNum(List<Long> distributionIds);

    /**
     * 门店总销量（门店所有商品真实销量+商品的虚拟销量）
     */
    Integer getStoreTotalSellNum(Long storeId);

    /**
     * 批量随机查询指定数量的门店下的铺货商品
     */
    Map<Long, List<DistributionRandomRPCVO>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, Integer limitNum);

    /**
     * 根据id查询铺货信息
     */
    List<StoreGoodsDTO> getByIds(List<Long> ids);

    /**
     * 批量查询处于已上架状态的商品 ID（未上架商品不返回）
     *
     * @param spuIds 商品 ID 列表
     * @return 已上架的商品 ID，无命中的返回空列表
     */
    List<Long> queryListedSpuIds(List<Long> spuIds);

    /**
     * 批量查询已上架铺货记录明细（未上架记录不返回）
     *
     * @param spuIds 商品 ID 列表
     * @param limit  返回条数上限
     * @return 铺货记录明细，按商品 ID 升序、同商品内按售价升序
     */
    List<ChannelGoodsRecordDTO> queryListedRecords(List<Long> spuIds, Integer limit);

    /**
     * 游标分页取有铺货记录的商品 ID（不过滤逻辑删除，供下游纠正历史残留）
     *
     * @param lastGoodsId 上一页最后一个商品 ID，首页传 0
     * @param size        单页条数
     * @return 商品 ID 列表，无更多数据返回空列表
     */
    List<Long> pageGoodsIdsWithDistribution(Long lastGoodsId, Integer size);
}
