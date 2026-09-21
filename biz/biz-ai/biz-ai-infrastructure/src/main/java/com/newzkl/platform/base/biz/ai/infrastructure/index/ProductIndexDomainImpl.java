package com.newzkl.platform.base.biz.ai.infrastructure.index;

import com.newzkl.platform.base.biz.ai.domain.index.ProductIndexDomain;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品索引 Domain 实现（ES @Document 风格：SpuPostDocument 即 schema，从字段驱动索引）
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductIndexDomainImpl implements ProductIndexDomain {

    private final VectorStoreGateway vectorStoreGateway;
    private final ISpuFacade spuFacade;

    @Override
    public void indexProduct(Long spuId) {
        SpuQuery query = new SpuQuery();
        query.setId(spuId);
        List<ApiSpuVO> spuList = spuFacade.spu(query);
        if (spuList == null || spuList.isEmpty()) {
            log.warn("商品不存在，跳过索引 spuId={}", spuId);
            return;
        }
        ApiSpuVO spu = spuList.get(0);

        // 构建 SpuPostDocument（ES @Document 风格：实体即 schema）
        SpuPostDocument doc = toDocument(spu);

        // 按 @EmbedField 字段拼接 Embedding 文本
        String embedText = doc.toEmbeddingText();
        // 按 @MetaField 字段提取 metadata（不过 Embedding，存入 Qdrant payload）
        var metadata = doc.toMetadata();
        // 用 spuId 做 Qdrant point ID
        String pointId = doc.pointId();
        // 所属 collection
        String collection = doc.collection();

        vectorStoreGateway.add(collection, List.of(embedText), metadata, List.of(pointId));
        log.info("商品索引完成 spuId={} textLength={}", spuId, embedText.length());
    }

    @Override
    public void indexProducts(List<Long> spuIds) {
        for (Long spuId : spuIds) {
            try {
                indexProduct(spuId);
            } catch (Exception e) {
                log.error("商品索引失败 spuId={}", spuId, e);
            }
        }
    }

    @Override
    public void removeProduct(Long spuId) {
        vectorStoreGateway.delete(AiCollectionEnum.SPU_POSTS.getCode(), List.of(String.valueOf(spuId)));
        log.info("商品索引已删除 spuId={}", spuId);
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
                spu.getSalePrice() != null ? spu.getSalePrice().getCent() : null,
                null, // auditPassTime（后续从事件流取）
                LocalDateTime.now()  // indexedAt
        );
    }
}
