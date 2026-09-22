package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexSourceApi;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品索引源端口实现（跨域调用 biz-goods SPU 契约，唯一触碰他域 facade 的位置）
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class SpuIndexSourceApiImpl implements SpuIndexSourceApi {

    private final ISpuFacade spuFacade;

    @Override
    public List<SpuPostDocument> listBySpuIds(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        List<ApiSpuVO> spuList = spuFacade.spuListByIds(spuIds);
        if (spuList == null || spuList.isEmpty()) {
            return List.of();
        }
        return spuList.stream().map(this::toDocument).collect(Collectors.toList());
    }

    /**
     * ApiSpuVO → SpuPostDocument（@EmbedField 字段填文本源，@MetaField 字段填元数据）
     */
    private SpuPostDocument toDocument(ApiSpuVO spu) {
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
                null, // auditPassTime（后续从事件流取）
                LocalDateTime.now(), // indexedAt
                false, // clientVisible（真实值由 SpuIndexApiImpl 按铺货与商品状态补齐）
                false // spuSaleable（同上）
        );
    }

    /**
     * 金额 → 分（未设置返回 null）
     */
    private static Long cent(Money money) {
        return money == null || money.isNull() ? null : money.getCent();
    }
}