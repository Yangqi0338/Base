package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionRandomInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * {@code DistributionApi} 本域实现
 *
 * <p>铺货数据已由 market.store_distribution 迁入 store.store_goods, 门店销量直接按本域铺货行汇总,
 * 不再跨域调 market; 随机铺货仍为 TODO, 入口 starter 侧远程 consumer 可覆盖。</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class DistributionApiDefaultImpl implements DistributionApi {

    private final StoreGoodsRepository storeGoodsRepository;

    @Override
    public Map<Long, List<DistributionRandomInfo>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, int limit) {
        // TODO[cross-service]: 远程 market 随机分销查询, 默认空 map
        return Collections.emptyMap();
    }

    /**
     * 门店销量 = 在架 SPU 铺货行 真实销量 + 虚拟销量
     *
     * <p>对齐 new-scm {@code StoreDistributionDAO.getStoreTotalSellNum}:
     * 仅统计 goods_state=上架 的 SPU 行, 销量含 spu 虚拟销量</p>
     *
     * @param storeId 门店ID
     * @return 门店销量, 入参为空返回 0
     */
    @Override
    public Integer getStoreTotalSellNum(Long storeId) {
        if (storeId == null) {
            return 0;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setStoreId(storeId);
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);
        List<StoreGoodsDTO> goodsList = storeGoodsRepository.queryDistributionsList(query);
        return goodsList.stream()
                .mapToInt(goods -> intOf(goods.getSellNum()) + intOf(goods.getVirtualSaleNum()))
                .sum();
    }

    /**
     * 计数列空值归零
     *
     * @param value 计数值
     * @return 非空值, 空返回 0
     */
    private static int intOf(Integer value) {
        return value == null ? 0 : value;
    }
}
