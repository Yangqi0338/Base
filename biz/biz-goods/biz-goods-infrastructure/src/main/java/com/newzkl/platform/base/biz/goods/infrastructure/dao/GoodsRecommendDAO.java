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
     * 按渠道商账号 + 推荐位类型构建查询条件
     *
     * <p>渠道商仅可操作自身推荐位, account_id 为必备过滤条件。</p>
     *
     * @param accountId 渠道商账号ID
     * @param type      推荐位类型
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<GoodsRecommendDO> getLw(Long accountId, RecommendEnum.Type type) {
        return new BaseLambdaQueryWrapper<GoodsRecommendDO>()
                .notEmptyEq(GoodsRecommendDO::getAccountId, accountId)
                .notEmptyEq(GoodsRecommendDO::getType, type);
    }
}
