package com.newzkl.platform.base.biz.ai.infrastructure.index;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexSourceApi;
import com.newzkl.platform.base.biz.ai.domain.index.ProductIndexDomain;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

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
    private final SpuIndexSourceApi spuIndexSourceApi;

    @Override
    public void indexProduct(Long spuId) {
        List<SpuPostDocument> docList = spuIndexSourceApi.listBySpuIds(List.of(spuId));
        if (docList.isEmpty()) {
            log.warn("商品不存在，跳过索引 spuId={}", spuId);
            return;
        }
        SpuPostDocument doc = docList.get(0);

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
}