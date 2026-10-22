package com.newzkl.platform.base.biz.goods.domain.recommend.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.repository.RecommendRepository;
import com.newzkl.platform.base.biz.goods.domain.recommend.service.RecommendDomain;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.facade.model.recommend.RecommendGoodsDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.recommend.RecommendGoodsVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.RecommendEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品推荐位领域服务实现
 */
@Service
@RequiredArgsConstructor
public class RecommendDomainImpl implements RecommendDomain {

    /**
     * 每个推荐位最大商品数
     */
    private static final int MAX_GOODS_COUNT = 5;

    private final RecommendRepository recommendRepository;
    private final SpuRepository spuRepository;

    @Override
    @Transactional
    public void recommendSave(Long accountId, RecommendEnum.Type type, List<RecommendGoodsDTO> goodsList) {
        // 入参校验: 同门店同 SPU 视为重复
        Set<String> goodsKeySet = new HashSet<>();
        for (RecommendGoodsDTO goods : goodsList) {
            if (!goodsKeySet.add(goods.getStoreId() + ":" + goods.getSpuId())) {
                ThrowsException.exception(BaseErrorCode.PARAM, "推荐位商品重复");
            }
        }
        // 按门店分组, 保持传入顺序
        Map<Long, List<RecommendGoodsDTO>> goodsByStore = goodsList.stream()
                .collect(Collectors.groupingBy(RecommendGoodsDTO::getStoreId, LinkedHashMap::new, Collectors.toList()));
        // 上限: 每个门店推荐位最多 MAX_GOODS_COUNT 个
        for (List<RecommendGoodsDTO> storeGoodsList : goodsByStore.values()) {
            if (storeGoodsList.size() > MAX_GOODS_COUNT) {
                ThrowsException.exception(BaseErrorCode.PARAM, "每个推荐位最多{}个商品", MAX_GOODS_COUNT);
            }
        }
        // 商品有效性: 全部存在、在售且属于本渠道
        List<Long> distinctSpuIdList = goodsList.stream().map(RecommendGoodsDTO::getSpuId).distinct().toList();
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(distinctSpuIdList);
        spuQuery.setStateList(List.of(SpuEnum.State.SALE));
        List<SpuDTO> spuList = spuRepository.listSelect(spuQuery);
        Set<Long> saleSpuIdSet = spuList.stream().map(SpuDTO::getId).collect(Collectors.toSet());
        if (saleSpuIdSet.size() != distinctSpuIdList.size()) {
            ThrowsException.exception(BaseErrorCode.PARAM, "存在不可用、非在售或非本渠道商品");
        }
        // 全量覆盖: 按门店先删该门店该类型下全部, 再按传入顺序落库 (sort 按门店内顺序重排)
        for (Map.Entry<Long, List<RecommendGoodsDTO>> entry : goodsByStore.entrySet()) {
            Long storeId = entry.getKey();
            List<RecommendGoodsDTO> storeGoodsList = entry.getValue();
            recommendRepository.deleteByStoreAndType(storeId, type);
            for (int i = 0; i < storeGoodsList.size(); i++) {
                RecommendGoodsDTO goods = storeGoodsList.get(i);
                goods.setAccountId(accountId);
                goods.setType(type);
                goods.setSort(i);
            }
            recommendRepository.batchSave(storeGoodsList);
        }
    }

    @Override
    public void recommendClear(RecommendEnum.Type type) {
        recommendRepository.deleteByType(type);
    }

    @Override
    public List<RecommendGoodsVO> recommendList(RecommendEnum.Type type) {
        List<RecommendGoodsDTO> recommendList = recommendRepository.listByType(type);
        if (recommendList.isEmpty()) {
            return List.of();
        }
        // 回填 SPU 展示信息, 保持 sort 顺序
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(recommendList.stream().map(RecommendGoodsDTO::getSpuId).toList());
        Map<Long, SpuDTO> spuMap = spuRepository.listSelect(spuQuery).stream()
                .collect(Collectors.toMap(SpuDTO::getId, spu -> spu));
        return recommendList.stream()
                .map(recommendGoodsDTO -> {
                    RecommendGoodsVO vo = new RecommendGoodsVO();
                    vo.setStoreId(recommendGoodsDTO.getStoreId());
                    vo.setSpuId(recommendGoodsDTO.getSpuId());
                    vo.setSort(recommendGoodsDTO.getSort());
                    SpuDTO spu = spuMap.get(recommendGoodsDTO.getSpuId());
                    if (spu != null) {
                        vo.setName(spu.getName());
                        vo.setTitle(spu.getTitle());
                        vo.setImg(spu.getImg());
                        vo.setSalePrice(spu.getSalePrice());
                    }
                    return vo;
                })
                .toList();
    }
}
