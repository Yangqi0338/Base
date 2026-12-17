package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionCategoryVO;

import java.util.List;
import java.util.Map;

/**
 * @author niu
 * @description: 铺货数仓
 * @date 2024/4/2 14:40
 */
public interface StoreGoodsRepository {

    Map<Long, String> mapStoreNames(List<Long> storeIds);
    /**
     * 条件修改
     */
    int update(StoreGoodsDTO dto, StoreGoodsQuery query);

    /**
     * 批量修改铺货
     */
    void batchUpdateStoreGoods(List<StoreGoodsDTO> storeGoodsList);

    /**
     * 原子累加门店 SPU 铺货行销量
     *
     * <p>只增不减, 退款不处理; 目标行限定 {@code data_type = SPU}; {@code delta <= 0} 不执行</p>
     *
     * @param storeId 门店主键
     * @param spuId   SPU 主键
     * @param delta   本次累加数量
     * @return 命中行数
     */
    int increaseSellNum(Long storeId, Long spuId, int delta);

    /**
     * 原子累加门店 SKU 铺货行销量
     *
     * <p>只增不减, 退款不处理; 目标行限定 {@code data_type = SKU}; {@code delta <= 0} 不执行</p>
     *
     * @param storeId 门店主键
     * @param skuId   SKU 主键
     * @param delta   本次累加数量
     * @return 命中行数
     */
    int increaseSkuSellNum(Long storeId, Long skuId, int delta);

    /**
     * 按渠道商批量汇总 SPU 销量
     *
     * @param channelId 渠道商账号ID
     * @param spuIds    SPU 主键集合
     * @return spuId → 店铺行销量合计; 无命中不落键
     */
    Map<Long, Integer> sumSellNumBySpu(Long channelId, List<Long> spuIds);

    /**
     * 查询铺货列表
     */
    Page<StoreGoodsDTO> page(StoreGoodsQuery query);

    /**
     * 查询铺货列表
     */
    List<StoreGoodsDTO> queryDistributionsList(StoreGoodsQuery query);

    /**
     * 查询铺货表数据
     */
    StoreGoodsDTO queryOneDistributions(StoreGoodsQuery query);

    /**
     * 保存单条铺货记录并返回数据库生成的主键
     *
     * @param storeGoods 铺货记录
     * @return 保存后的铺货记录
     */
    StoreGoodsDTO save(StoreGoodsDTO storeGoods);

    void batchSave(List<StoreGoodsDTO> storeGoodsList);

    int delGoods(Long goodsId,Long accountId);

    /**
     * 按铺货记录主键查商品ID
     *
     * @param id        铺货记录ID
     * @param channelId 渠道商账号ID, 限定归属
     * @return 商品ID, 未命中返回 null
     */
    Long queryGoodsIdById(Long id, Long channelId);

    /**
     * 按渠道商与铺货记录主键批量查询铺货行
     *
     * <p>批量改价/上下架入参只带铺货记录主键, 不带数据类型, 需按主键回查出真实父子关系与当前状态,
     * 查询按渠道商限定归属, 只返回调用方名下仍有效的铺货行</p>
     *
     * @param channelId 渠道商账号ID, 不能为空
     * @param idList    铺货记录主键集合
     * @return 命中的铺货行, 恒非 null
     */
    List<StoreGoodsDTO> queryDistributionsByIds(Long channelId, List<Long> idList);

    /**
     * 渠道商取消选品
     *
     * <p>按商品ID + 渠道商逻辑删除该商品的全部铺货记录(含SPU与SKU级); 上架/销量校验由
     * {@code StoreGoodsDomain#cancelSelected} 先行拦截</p>
     *
     * @param goodsId   商品ID
     * @param channelId 渠道商账号ID
     */
    void cancelSelected(Long goodsId, Long channelId);

    /**
     * 统计可删除的铺货商品数量（下架/待上架且销量为0的商品级记录）
     */
    Long countDeletableGoods(List<Long> uniqueGoodsIdList, Long accountId);

    List<DistributionCategoryVO> getDistributionGoodsCategory(Long storeId);

    /**
     * 铺货列表随机分页查询
     */
    Page<StoreGoodsDTO> randomSelectedGoodsPage(DistributionRandomQuery query);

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
     * 批量查询渠道商已铺货的商品id集合
     *
     * @param channelId 渠道商账号ID
     * @param spuIdList  候选商品id(spuId)集合
     * @return 在铺货表中存在记录的商品id集合, 恒非 null
     */
    List<Long> queryChannelExistSpuIdList(Long channelId, List<Long> spuIdList);

    /**
     * 批量随机查询指定数量的门店下的铺货商品
     */
    List<StoreGoodsDTO> queryRandomStoreGoods(StoreGoodsQuery query);

    /**
     * 详情
     */
    StoreGoodsDTO detail(StoreGoodsQuery query);

    /**
     * 按主键查铺货行 (不存在返回 null)
     */
    StoreGoodsDTO findById(Long id);
}
