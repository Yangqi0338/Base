package com.newzkl.platform.base.biz.ai.domain.index;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.GoodsCatalogApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.ai.model.goods.SpuSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品向量索引同步领域服务
 *
 * <p>按商品实时在架状态二分: 在架商品补齐缺失索引, 非在架商品摘除已有索引;
 * 补点与摘点均先判索引是否已存在, 已存在的不重建、不存在的不删除</p>
 */
@Service
@RequiredArgsConstructor
public class SpuIndexSyncDomain {

    private final GoodsCatalogApi goodsCatalogApi;
    private final SpuIndexApi spuIndexApi;

    /**
     * 取本批在架商品 ID
     *
     * <p>快照取数异常向上抛出, 由入口按各自的重试与中断口径处理</p>
     *
     * @param spuIds 待同步商品 ID
     * @return 在架商品 ID 集合
     */
    public Set<Long> onShelfSpuIds(List<Long> spuIds) {
        return goodsCatalogApi.listSnapshots(spuIds).stream()
                .filter(SpuSnapshot::isOnShelf)
                .map(snapshot -> snapshot.getIndexSource().getSpuId())
                .collect(Collectors.toSet());
    }

    /**
     * 按在架状态补齐或摘除索引
     *
     * <p>索引写入异常向上抛出, 由入口决定中断或重试</p>
     *
     * @param spuIds     待同步商品 ID
     * @param onShelfIds 其中在架的商品 ID
     * @return 本批索引变更数量
     */
    public SpuIndexSyncResult apply(List<Long> spuIds, Set<Long> onShelfIds) {
        List<Long> onShelfList = new ArrayList<>();
        List<Long> offShelfList = new ArrayList<>();
        for (Long spuId : spuIds) {
            (onShelfIds.contains(spuId) ? onShelfList : offShelfList).add(spuId);
        }
        spuIndexApi.indexIfAbsent(onShelfList);
        spuIndexApi.removeIfExists(offShelfList);
        return new SpuIndexSyncResult(onShelfList.size(), offShelfList.size());
    }

    /**
     * 本批索引同步数量
     *
     * @param onShelf  补齐索引的商品数
     * @param offShelf 摘除索引的商品数
     */
    public record SpuIndexSyncResult(int onShelf, int offShelf) {
    }
}
