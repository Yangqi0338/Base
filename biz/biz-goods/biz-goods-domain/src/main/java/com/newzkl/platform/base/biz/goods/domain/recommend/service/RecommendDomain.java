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
     * <p>渠道商仅可推荐本渠道 SPU, 数据按门店隔离 (门店取自 store_account 当前账号的默认门店)。</p>
     *
     * @param accountId 渠道商账号ID
     * @param type      推荐位类型
     * @param spuIdList 全量商品 SPU ID 列表
     */
    void recommendSave(Long accountId, RecommendEnum.Type type, List<Long> spuIdList);

    /**
     * 清空推荐位
     *
     * @param accountId 渠道商账号ID
     * @param type      推荐位类型
     */
    void recommendClear(Long accountId, RecommendEnum.Type type);

    /**
     * 查询推荐位商品列表 (含 SPU 展示信息, 按 sort 升序)
     *
     * @param accountId 渠道商账号ID
     * @param type      推荐位类型
     * @return 推荐位商品列表
     */
    List<RecommendGoodsVO> recommendList(Long accountId, RecommendEnum.Type type);
}
