package com.newzkl.platform.base.biz.goods.domain.adapt.repository;

import com.newzkl.platform.base.biz.goods.facade.model.recommend.RecommendGoodsDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;

import java.util.List;

/**
 * 商品推荐位仓储
 */
public interface RecommendRepository {

    /**
     * 删除指定门店某推荐位类型下全部商品
     *
     * @param storeId 门店ID
     * @param type    推荐位类型
     */
    void deleteByStoreAndType(Long storeId, RecommendEnum.Type type);

    /**
     * 批量保存推荐位商品
     *
     * @param recommendList 推荐位商品列表 (storeId 已赋值, sort 已按展示顺序赋值)
     */
    void batchSave(List<RecommendGoodsDTO> recommendList);

    /**
     * 查询指定门店某推荐位类型下全部商品 (按 sort 升序)
     *
     * @param storeId 门店ID
     * @param type    推荐位类型
     * @return 推荐位商品列表
     */
    List<RecommendGoodsDTO> listByStoreAndType(Long storeId, RecommendEnum.Type type);

    /**
     * 删除某推荐位类型下全部门店商品
     *
     * @param type 推荐位类型
     */
    void deleteByType(RecommendEnum.Type type);

    /**
     * 查询某推荐位类型下全部门店商品 (按 sort 升序)
     *
     * @param type 推荐位类型
     * @return 推荐位商品列表
     */
    List<RecommendGoodsDTO> listByType(RecommendEnum.Type type);
}
