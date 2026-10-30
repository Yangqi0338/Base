package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.GoodsCatalogApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.ai.infrastructure.support.QiniuImageSupport;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.biz.ai.model.goods.SpuSnapshot;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 商品向量索引端口实现（文档实体定义即索引口径，从字段驱动索引）
 *
 * <p>单个商品建两个点：文本点承载语义检索，主图点承载外观检索，两点共享同一份元数据，
 * 因此范围过滤与卡片字段对两类点一致生效；摘点时两点一并删除</p>
 *
 * <p>建点前先判定索引是否已存在：上架只补缺失的商品，下架只处理已建索引的商品</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpuIndexApiImpl implements SpuIndexApi {

    private final VectorStoreGateway vectorStoreGateway;
    private final GoodsCatalogApi goodsCatalogApi;

    @Override
    public void indexIfAbsent(Collection<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        // 已建索引的商品跳过，避免重复消耗 Embedding；判定不可用时按未建索引处理，宁可重建也不漏建
        Set<String> existing = existingIndexIds(spuIds);
        List<Long> missing = existing == null
                ? new ArrayList<>(spuIds)
                : spuIds.stream().filter(spuId -> !existing.contains(String.valueOf(spuId))).toList();
        if (missing.isEmpty()) {
            log.info("商品索引已存在，跳过重建 spuIdCount={}", spuIds.size());
            return;
        }
        List<SpuSnapshot> snapshots;
        try {
            // 一次取数拿到索引源文档与在架标记，不再按单条商品各取一次
            snapshots = goodsCatalogApi.listSnapshots(missing);
        } catch (Exception e) {
            log.error("商品索引源取数失败 spuIdCount={}", missing.size(), e);
            return;
        }
        if (snapshots.isEmpty()) {
            log.warn("商品不存在，跳过索引 spuIdCount={}", missing.size());
            return;
        }
        for (SpuSnapshot snapshot : snapshots) {
            try {
                indexDocument(snapshot.getIndexSource());
            } catch (Exception e) {
                log.error("商品索引失败 spuId={}", snapshot.getIndexSource().getSpuId(), e);
            }
        }
    }

    @Override
    public void removeIfExists(Collection<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        // 判定不可用时按已建索引处理，宁可多发一次删除（幂等）也不留下已下架商品的残留索引
        Set<String> existing = existingIndexIds(spuIds);
        List<Long> targets = existing == null
                ? new ArrayList<>(spuIds)
                : spuIds.stream().filter(spuId -> existing.contains(String.valueOf(spuId))).toList();
        if (targets.isEmpty()) {
            log.info("商品索引不存在，无需删除 spuIdCount={}", spuIds.size());
            return;
        }
        for (Long spuId : targets) {
            try {
                removeIndex(spuId);
            } catch (Exception e) {
                log.error("商品索引删除失败 spuId={}", spuId, e);
            }
        }
    }

    /**
     * 判定这批商品是否已建索引（以文本点为商品级代表，主图点不单独判定）
     *
     * @param spuIds 商品 ID 集合
     * @return 已建索引的商品 ID 集合，判定不可用时返回 null 由调用方按安全方向兜底
     */
    private Set<String> existingIndexIds(Collection<Long> spuIds) {
        List<String> pointIds = spuIds.stream().map(String::valueOf).toList();
        try {
            return vectorStoreGateway.existingIds(AiCollectionEnum.SPU_POSTS.getCode(), pointIds);
        } catch (Exception e) {
            log.warn("商品索引存在性判定失败 spuIdCount={}, {}", spuIds.size(), e.getMessage());
            return null;
        }
    }

    /**
     * 单个商品索引（文本点 + 主图点）
     *
     * @param doc 商品文档
     */
    private void indexDocument(SpuPostDocument doc) {
        // 按 @EmbedField 字段拼接 Embedding 文本
        String embedText = doc.toEmbeddingText();
        // 按 @MetaField 字段提取 metadata（不过 Embedding，存入 Qdrant payload）
        Map<String, Object> metadata = doc.toMetadata();
        // 用 spuId 做 Qdrant point ID
        String pointId = doc.pointId();
        // 所属 collection
        String collection = doc.collection();

        vectorStoreGateway.add(collection, List.of(embedText), metadata, List.of(pointId));
        log.info("商品索引完成 spuId={} textLength={}", doc.getSpuId(), embedText.length());

        indexMainImage(doc);
    }

    /**
     * 主图索引（单张主图独立建点，与文本点共享同一份元数据）
     *
     * <p>主图为空时清理历史图点，避免残留旧图被检索命中
     *
     * @param doc 商品文档
     */
    private void indexMainImage(SpuPostDocument doc) {
        String collection = doc.collection();
        Long spuId = doc.getSpuId();
        try {
            String mainImageUrl = doc.getMainImageUrl();
            if (mainImageUrl == null || mainImageUrl.isBlank()) {
                vectorStoreGateway.delete(collection, List.of(doc.imagePointId()));
                return;
            }
            // 向量化用压缩后的图片地址（省 token），payload 内保留原始地址供对外展示
            vectorStoreGateway.addImages(collection, List.of(QiniuImageSupport.embeddingUrl(mainImageUrl)),
                    doc.toMetadata(), List.of(doc.imagePointId()));
            log.info("商品主图索引完成 spuId={}", spuId);
        } catch (Exception e) {
            // 图片向量失败不影响已写入的文本索引，仅外观检索能力降级
            log.warn("商品图片索引失败 spuId={}, {}", spuId, e.getMessage());
        }
    }

    /**
     * 单个商品摘点（文本点与主图点一并删除）
     *
     * @param spuId 商品 ID
     */
    private void removeIndex(Long spuId) {
        // 文本点与主图点一并删除，避免图点残留成为检索命中却已下架的商品
        vectorStoreGateway.delete(AiCollectionEnum.SPU_POSTS.getCode(),
                List.of(String.valueOf(spuId), SpuPostDocument.imagePointIdOf(spuId)));
        log.info("商品索引已删除 spuId={}", spuId);
    }
}
