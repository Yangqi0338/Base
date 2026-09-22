package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.ClientVisibleGoodsApi;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.market.facade.StoreGoodsFacade;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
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
    public List<Long> queryVisibleSpuIds(List<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return new ArrayList<>();
        }
        // 先按铺货上架收敛候选, 无候选时不再查询商品状态
        List<Long> listedSpuIds = storeGoodsFacade.listListedSpuIds(spuIds);
        if (CollUtil.isEmpty(listedSpuIds)) {
            return new ArrayList<>();
        }
        return filterSaleable(listedSpuIds);
    }

    @Override
    public List<Long> querySaleableSpuIds(List<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return new ArrayList<>();
        }
        return filterSaleable(spuIds);
    }

    @Override
    public List<Long> pageStockedSpuIds(Long lastSpuId, Integer size) {
        return storeGoodsFacade.pageGoodsIdsWithDistribution(lastSpuId, size);
    }

    /**
     * 按未下架白名单过滤商品 ID
     *
     * @param spuIds 商品 ID 列表
     * @return 未被下架的商品 ID，查询不到的商品不出现
     */
    private List<Long> filterSaleable(List<Long> spuIds) {
        List<ApiSpuVO> spuList = spuFacade.spuListByIds(spuIds);
        if (CollUtil.isEmpty(spuList)) {
            return new ArrayList<>();
        }
        List<Long> saleableSpuIds = new ArrayList<>();
        for (ApiSpuVO spu : spuList) {
            if (spu.getId() != null && VISIBLE_STATES.contains(spu.getState())) {
                saleableSpuIds.add(spu.getId());
            }
        }
        return saleableSpuIds;
    }
}