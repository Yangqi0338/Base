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
     * 按推荐位类型构建查询条件
     *
     * @param type 推荐位类型
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<GoodsRecommendDO> getLw(RecommendEnum.Type type) {
        return new BaseLambdaQueryWrapper<GoodsRecommendDO>()
                .notEmptyEq(GoodsRecommendDO::getType, type);
    }
}
