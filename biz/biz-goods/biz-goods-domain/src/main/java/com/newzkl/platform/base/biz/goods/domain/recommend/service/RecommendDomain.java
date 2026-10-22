package com.newzkl.platform.base.biz.goods.domain.recommend.service;

import com.newzkl.platform.base.biz.goods.facade.model.recommend.RecommendGoodsDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.recommend.RecommendGoodsVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;

import java.util.List;

/**
 * 商品推荐位领域服务
 */
public interface RecommendDomain {

    /**
     * 保存推荐位商品 (按门店分组全量覆盖, 传入顺序即展示顺序)
     *
     * <p>渠道商仅可推荐本渠道 SPU, 商品成对携带 storeId + spuId, 可跨门店;
     * 数据按门店隔离, 仅覆盖入参涉及的门店。</p>
     *
     * @param accountId 渠道商账号ID (留溯源)
     * @param type      推荐位类型
     * @param goodsList 全量商品列表 (storeId + spuId 即一个商品)
     */
    void recommendSave(Long accountId, RecommendEnum.Type type, List<RecommendGoodsDTO> goodsList);

    /**
     * 清空推荐位
     *
     * @param type 推荐位类型
     */
    void recommendClear(RecommendEnum.Type type);

    /**
     * 查询推荐位商品列表 (含 SPU 展示信息与归属门店, 按 sort 升序, 不按门店过滤)
     *
     * @param type 推荐位类型
     * @return 推荐位商品列表
     */
    List<RecommendGoodsVO> recommendList(RecommendEnum.Type type);
}
