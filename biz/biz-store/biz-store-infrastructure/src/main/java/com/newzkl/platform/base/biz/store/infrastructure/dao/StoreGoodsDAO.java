package com.newzkl.platform.base.biz.store.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreGoodsDO;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionCategoryVO;
import com.newzkl.platform.base.biz.store.model.vo.DistributionRandomVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * StoreGoodsDAO继承基类
 */
@Mapper
@Repository
public interface StoreGoodsDAO extends BaseMapper<StoreGoodsDO> {

    /**
     * 查询门店铺货商品的分类列表
     */
    List<DistributionCategoryVO> queryDistributionGoodsCategory(@Param("storeId") Long storeId);

    /**
     * 按渠道商与铺货记录主键批量查询铺货行
     *
     * <p>供批量改价/上下架按主键回查父子关系与当前状态, 语句见同名 mapper, 归属由渠道商限定</p>
     *
     * @param channelId 渠道商账号ID, 限定数据归属
     * @param idList    铺货记录主键集合, 调用方保证非空
     * @return 命中的铺货行, 恒非 null
     */
    List<StoreGoodsDO> queryDistributionsByIds(@Param("channelId") Long channelId, @Param("idList") List<Long> idList);

    /**
     * 铺货列表随机分页查询
     */
    Page<DistributionRandomVO> randomSelectedGoodsPage(Page<?> page, @Param("query")DistributionRandomQuery query);

    /**
     * 随机查询推荐商品列表
     * @param limitNum 限制数量
     * @return 推荐商品列表
     */
    List<DistributionGoodsDetailRes> queryRandomRecommendationDistributions(@Param("limitNum") Integer limitNum);

    /**
     * 查询推荐门店列表（每个门店销量最好的商品，按销量排序）
     * @param limitNum 限制数量
     * @return 推荐门店列表
     */
    List<DistributionGoodsDetailRes> queryRecommendationStores(@Param("limitNum") Integer limitNum);

    /**
     * 构建 StoreGoods 查询条件的 QueryWrapper
     *
     * <p>主键定位沿用 {@link StoreGoodsQuery#getIdList()}: 原 {@code getLwById} 的
     * 无条件等值改为非空条件, 单元素仍生成等值条件, 空集合不产生条件。</p>
     */
    default BaseLambdaQueryWrapper<StoreGoodsDO> getLw(StoreGoodsQuery query) {
        BaseLambdaQueryWrapper<StoreGoodsDO> wrapper = new BaseLambdaQueryWrapper<StoreGoodsDO>()
                .notEmptyIn(StoreGoodsDO::getId, query.getIdList())
                .notEmptyIn(StoreGoodsDO::getState, query.getStateList())
                .notEmptyIn(StoreGoodsDO::getSubState, query.getSubStateList())
                .notNullNe(StoreGoodsDO::getState, query.getStateNot())
                .notEmptyLike(StoreGoodsDO::getName, query.getName())
                .notEmptyEq(StoreGoodsDO::getSpuCode, query.getSpuCode())
                .notEmptyIn(StoreGoodsDO::getSpuCategoryId, query.getCategoryIdList())
                .notEmptyIn(StoreGoodsDO::getGoodsId, query.getGoodsIds())
                .notEmptyIn(StoreGoodsDO::getSpuId, query.getSpuIdList())
                .notEmptyIn(StoreGoodsDO::getStoreId, query.getStoreIds())
                .notEmptyEq(StoreGoodsDO::getSkuId, query.getSkuId())
                .notEmptyEq(StoreGoodsDO::getChannelId, query.getChannelId())
                .notEmptyEq(StoreGoodsDO::getMarketId, query.getMarketId())
                .notEmptyEq(StoreGoodsDO::getDataType, query.getDataType())
                .between(StoreGoodsDO::getSellPrice, query.getSellPrice())
                .between(StoreGoodsDO::getSupplierPrice, query.getSupplierPrice())
                .between(StoreGoodsDO::getUpTime, query.getUpTime())
                .notEmptyEq(StoreGoodsDO::getSellNum, query.getSellNum())
                .notNull(StoreGoodsDO::getRecommendationTime, query.getIsRecommended())
                ;
        wrapper.orderBy(query);
        return wrapper;
    }
}
