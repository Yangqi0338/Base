package com.newzkl.platform.base.biz.goods.domain.adapt.repository;

import com.newzkl.platform.base.biz.goods.facade.model.recommend.RecommendGoodsDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;

import java.util.List;

/**
 * 商品推荐位仓储
 */
public interface RecommendRepository {

    /**
     * 删除推荐位类型下全部商品
     *
     * @param type 推荐位类型
     */
    void deleteByType(RecommendEnum.Type type);

    /**
     * 批量保存推荐位商品
     *
     * @param recommendList 推荐位商品列表 (sort 已按展示顺序赋值)
     */
    void batchSave(List<RecommendGoodsDTO> recommendList);

    /**
     * 查询推荐位类型下全部商品 (按 sort 升序)
     *
     * @param type 推荐位类型
     * @return 推荐位商品列表
     */
    List<RecommendGoodsDTO> listByType(RecommendEnum.Type type);
}
