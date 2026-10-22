package com.newzkl.platform.base.biz.goods.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.GoodsRecommendDO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商品推荐位 DAO
 */
@Mapper
public interface GoodsRecommendDAO extends BaseMapper<GoodsRecommendDO> {

    /**
     * 按门店 + 推荐位类型构建查询条件
     *
     * <p>推荐位数据按门店隔离, store_id 为必备过滤条件。</p>
     *
     * @param storeId 门店ID
     * @param type    推荐位类型
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<GoodsRecommendDO> getLw(Long storeId, RecommendEnum.Type type) {
        return new BaseLambdaQueryWrapper<GoodsRecommendDO>()
                .notEmptyEq(GoodsRecommendDO::getStoreId, storeId)
                .notEmptyEq(GoodsRecommendDO::getType, type);
    }

    /**
     * 按推荐位类型构建查询条件 (不按门店过滤)
     *
     * @param type 推荐位类型
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<GoodsRecommendDO> getLw(RecommendEnum.Type type) {
        return new BaseLambdaQueryWrapper<GoodsRecommendDO>()
                .notEmptyEq(GoodsRecommendDO::getType, type);
    }
}
