package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.ClientVisibleGoodsApi;
import com.newzkl.platform.base.biz.ai.model.visibility.SpuVisibility;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.market.facade.StoreGoodsFacade;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * C 端商品可见性端口实现（铺货已上架与商品未下架两处取数后合成，唯一跨域触碰点）
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class ClientVisibleGoodsApiImpl implements ClientVisibleGoodsApi {

    /**
     * 商品未下架的可售状态（仓库中 / 在售，排除平台下架与供应商下架）
     */
    private static final Set<SpuEnum.State> VISIBLE_STATES = Set.of(SpuEnum.State.STORE, SpuEnum.State.SALE);

    private final StoreGoodsFacade storeGoodsFacade;

    private final ISpuFacade spuFacade;

    @Override
    public Map<Long, SpuVisibility> queryVisibility(List<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return Map.of();
        }
        // 未下架口径与铺货无关, 必须对全部入参取商品状态
        Set<Long> saleableIds = saleableIds(spuIds);
        if (saleableIds.isEmpty()) {
            return Map.of();
        }
        // 已下架的商品不可能可见, 铺货查询只带未下架的入参
        Set<Long> listedIds = new HashSet<>(storeGoodsFacade.listListedSpuIds(new ArrayList<>(saleableIds)));
        Map<Long, SpuVisibility> visibilityMap = new HashMap<>();
        for (Long spuId : spuIds) {
            boolean saleable = saleableIds.contains(spuId);
            visibilityMap.put(spuId, new SpuVisibility(saleable && listedIds.contains(spuId), saleable));
        }
        return visibilityMap;
    }

    @Override
    public List<Long> pageStockedSpuIds(Long lastSpuId, Integer size) {
        return storeGoodsFacade.pageGoodsIdsWithDistribution(lastSpuId, size);
    }

    /**
     * 取未下架商品 ID 集合（未下架白名单的唯一出口）
     *
     * @param spuIds 商品 ID 列表
     * @return 未被下架的商品 ID 集合, 查不到或已下架的不出现
     */
    private Set<Long> saleableIds(List<Long> spuIds) {
        List<ApiSpuVO> spuList = spuFacade.spuListByIds(spuIds);
        if (CollUtil.isEmpty(spuList)) {
            return Set.of();
        }
        Set<Long> saleableIds = new HashSet<>();
        for (ApiSpuVO spu : spuList) {
            if (spu.getId() != null && VISIBLE_STATES.contains(spu.getState())) {
                saleableIds.add(spu.getId());
            }
        }
        return saleableIds;
    }
}