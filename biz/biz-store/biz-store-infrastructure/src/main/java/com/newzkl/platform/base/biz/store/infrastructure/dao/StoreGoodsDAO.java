package com.newzkl.platform.base.biz.store.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreGoodsDO;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionCategoryVO;
import com.newzkl.platform.base.biz.store.model.vo.DistributionGoodsInfoVO;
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
     * 查询铺货商品信息
     */
    DistributionGoodsInfoVO queryGoodsDistribution(@Param("goodsId") Long goodsId, @Param("channelId")Long channelId);

    /**
     * 查询铺货商品sku信息
     */
    List<DistributionGoodsInfoVO> queryGoodsDistributionSku(@Param("goodsId") Long goodsId);

    /**
     * 查询门店铺货商品的分类列表
     */
    List<DistributionCategoryVO> queryDistributionGoodsCategory(@Param("storeId") Long storeId);

    /**
     * 铺货列表随机分页查询
     */
    Page<DistributionRandomVO> randomSelectedGoodsPage(Page<?> page, @Param("query")DistributionRandomPageQuery query);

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
     */
    default BaseLambdaQueryWrapper<StoreGoodsDO> getLw(StoreGoodsQuery query) {
        BaseLambdaQueryWrapper<StoreGoodsDO> wrapper = new BaseLambdaQueryWrapper<StoreGoodsDO>()
                .notEmptyIn(StoreGoodsDO::getState, query.getStateList())
                .notNullNe(StoreGoodsDO::getState, query.getStateNot())
                .notEmptyLike(StoreGoodsDO::getName, query.getName())
                .notEmptyEq(StoreGoodsDO::getSpuCategoryId, query.getCategoryId())
                .notEmptyIn(StoreGoodsDO::getGoodsId, query.getGoodsIds())
                .notEmptyIn(StoreGoodsDO::getSpuId, query.getSpuIdList())
                .notEmptyIn(StoreGoodsDO::getStoreId, query.getStoreIds())
                .notEmptyEq(StoreGoodsDO::getSkuId, query.getSkuId())
                .notEmptyEq(StoreGoodsDO::getChannelId, query.getChannelId())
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
