package com.newzkl.platform.base.biz.goods.domain.adapt.repository;

import com.newzkl.platform.base.biz.goods.facade.model.recommend.RecommendGoodsDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;

import java.util.List;

/**
 * 商品推荐位仓储
 */
public interface RecommendRepository {

    /**
     * 删除指定渠道商某推荐位类型下全部商品
     *
     * @param accountId 渠道商账号ID
     * @param type      推荐位类型
     */
    void deleteByAccountAndType(Long accountId, RecommendEnum.Type type);

    /**
     * 批量保存推荐位商品
     *
     * @param recommendList 推荐位商品列表 (accountId 已赋值, sort 已按展示顺序赋值)
     */
    void batchSave(List<RecommendGoodsDTO> recommendList);

    /**
     * 查询指定渠道商某推荐位类型下全部商品 (按 sort 升序)
     *
     * @param accountId 渠道商账号ID
     * @param type      推荐位类型
     * @return 推荐位商品列表
     */
    List<RecommendGoodsDTO> listByAccountAndType(Long accountId, RecommendEnum.Type type);
}
