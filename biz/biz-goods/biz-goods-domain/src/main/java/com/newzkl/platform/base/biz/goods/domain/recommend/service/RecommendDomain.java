package com.newzkl.platform.base.biz.goods.domain.recommend.service;

import com.newzkl.platform.base.biz.goods.model.goods.vo.recommend.RecommendGoodsVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;

import java.util.List;

/**
 * 商品推荐位领域服务
 */
public interface RecommendDomain {

    /**
     * 保存推荐位商品 (全量覆盖, 传入顺序即展示顺序)
     *
     * @param type      推荐位类型
     * @param spuIdList 全量商品 SPU ID 列表
     */
    void recommendSave(RecommendEnum.Type type, List<Long> spuIdList);

    /**
     * 清空推荐位
     *
     * @param type 推荐位类型
     */
    void recommendClear(RecommendEnum.Type type);

    /**
     * 查询推荐位商品列表 (含 SPU 展示信息, 按 sort 升序)
     *
     * @param type 推荐位类型
     * @return 推荐位商品列表
     */
    List<RecommendGoodsVO> recommendList(RecommendEnum.Type type);
}
