package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.GoodsCatalogApi;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品目录能力端口实现（跨域调用 biz-goods 商品契约，唯一触碰商品域 facade 的位置）
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class GoodsCatalogApiImpl implements GoodsCatalogApi {

    /**
     * 商品在架状态（仓库中 / 在售，排除平台下架与供应商下架）
     */
    private static final Set<SpuEnum.State> ON_SHELF_STATES = Set.of(SpuEnum.State.STORE, SpuEnum.State.SALE);

    private final ISpuFacade spuFacade;

    @Override
    public List<SpuPostDocument> listIndexSource(List<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return List.of();
        }
        List<ApiSpuVO> spuList = spuFacade.spuListByIds(spuIds);
        if (CollUtil.isEmpty(spuList)) {
            return List.of();
        }
        return spuList.stream().map(GoodsCatalogApiImpl::toDocument).toList();
    }

    @Override
    public List<Long> pageAuditPassedSpuIds(Long lastSpuId, Integer size) {
        return spuFacade.pageSuccAuditSpuIds(lastSpuId, size);
    }

    @Override
    public Set<Long> onShelfSpuIds(List<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return Set.of();
        }
        List<ApiSpuVO> spuList = spuFacade.spuListByIds(spuIds);
        if (CollUtil.isEmpty(spuList)) {
            return Set.of();
        }
        Set<Long> onShelfIds = new HashSet<>();
        for (ApiSpuVO spu : spuList) {
            if (spu.getId() != null && ON_SHELF_STATES.contains(spu.getState())) {
                onShelfIds.add(spu.getId());
            }
        }
        return onShelfIds;
    }

    /**
     * ApiSpuVO → SpuPostDocument（@EmbedField 字段填文本源，@MetaField 字段填元数据）
     *
     * @param spu 商品契约
     * @return 索引文档
     */
    private static SpuPostDocument toDocument(ApiSpuVO spu) {
        String paramSummary = "";
        if (spu.getParamAttributeList() != null) {
            paramSummary = spu.getParamAttributeList().stream()
                    .map(attr -> attr.getName() + ":" + attr.getValue())
                    .collect(Collectors.joining(" "));
        }
        return new SpuPostDocument(
                // @EmbedField 字段（向量检索文本源）
                spu.getTitle() != null ? spu.getTitle() : spu.getName(),
                spu.getDetail(),
                null, // sellingPoints（后续从 SPU 扩展字段取）
                spu.getCategoryName(),
                paramSummary,
                // @MetaField 字段（元数据，不过 Embedding）
                spu.getId(),
                spu.getAccountId(),
                spu.getCategoryId(),
                spu.getBrandName(),
                // 价格区间（审核通过时写入的权威聚合值，分单位）
                cent(spu.getSalePriceBegan()),
                cent(spu.getSalePriceEnd()),
                cent(spu.getSupplierPriceBegan()),
                cent(spu.getSupplierPriceEnd()),
                // 主图（单张，进 payload 供卡片渲染，另以图片向量单独建点）
                spu.getImg(),
                LocalDateTime.now()
        );
    }

    /**
     * 金额 → 分（未设置返回 null）
     *
     * @param money 金额
     * @return 分单位金额，未设置返回 null
     */
    private static Long cent(Money money) {
        return money == null || money.isNull() ? null : money.getCent();
    }
}