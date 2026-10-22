package com.newzkl.platform.base.biz.goods.domain.recommend.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.StoreApi;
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
    private final StoreApi storeApi;

    /**
     * 解析当前账号的默认门店ID
     *
     * <p>推荐位数据按门店隔离, 门店从 store_account 取当前账号的默认门店。</p>
     *
     * @param accountId 账号ID
     * @return 默认门店ID
     */
    private Long resolveStoreId(Long accountId) {
        Long storeId = storeApi.defaultStoreId(accountId);
        if (storeId == null) {
            ThrowsException.exception(BaseErrorCode.PARAM, "当前账号未绑定门店");
        }
        return storeId;
    }

    @Override
    @Transactional
    public void recommendSave(Long accountId, RecommendEnum.Type type, List<Long> spuIdList) {
        Long storeId = resolveStoreId(accountId);
        // 入参校验: 去重 + 上限
         List<Long> distinctSpuIdList = spuIdList.stream().distinct().toList();
        if (distinctSpuIdList.size() != spuIdList.size()) {
            ThrowsException.exception(BaseErrorCode.PARAM, "推荐位商品重复");
        }
        if (spuIdList.size() > MAX_GOODS_COUNT) {
            ThrowsException.exception(BaseErrorCode.PARAM, "每个推荐位最多{}个商品", MAX_GOODS_COUNT);
        }
        // 商品有效性: 全部存在、在售且属于本渠道
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(distinctSpuIdList);
        spuQuery.setStateList(List.of(SpuEnum.State.SALE));
        List<SpuDTO> spuList = spuRepository.listSelect(spuQuery);
        Set<Long> saleSpuIdSet = spuList.stream().map(SpuDTO::getId).collect(Collectors.toSet());
        if (saleSpuIdSet.size() != distinctSpuIdList.size()) {
            ThrowsException.exception(BaseErrorCode.PARAM, "存在不可用、非在售或非本渠道商品");
        }
        // 全量覆盖: 先删该门店该类型下全部, 再按传入顺序落库
        recommendRepository.deleteByStoreAndType(storeId, type);
        List<RecommendGoodsDTO> recommendList = new ArrayList<>(spuIdList.size());
        for (int i = 0; i < spuIdList.size(); i++) {
            recommendList.add(RecommendGoodsDTO.builder()
                    .accountId(accountId)
                    .storeId(storeId)
                    .type(type)
                    .spuId(spuIdList.get(i))
                    .sort(i)
                    .build());
        }
        recommendRepository.batchSave(recommendList);
    }

    @Override
    public void recommendClear(Long accountId, RecommendEnum.Type type) {
        recommendRepository.deleteByStoreAndType(resolveStoreId(accountId), type);
    }

    @Override
    public List<RecommendGoodsVO> recommendList(Long accountId, RecommendEnum.Type type) {
        List<RecommendGoodsDTO> recommendList = recommendRepository.listByStoreAndType(resolveStoreId(accountId), type);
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
