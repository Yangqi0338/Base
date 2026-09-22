package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.ClientVisibleGoodsApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexSourceApi;
import com.newzkl.platform.base.biz.ai.infrastructure.support.QiniuImageSupport;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.biz.ai.model.visibility.SpuVisibility;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 商品向量索引端口实现（文档实体定义即索引口径，从字段驱动索引）
 *
 * <p>单个商品建两个点：文本点承载语义检索，主图点承载外观检索，两点共享同一份元数据，
 * 因此范围过滤与卡片字段对两类点一致生效</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpuIndexApiImpl implements SpuIndexApi {

    /**
     * 批量刷新时的分批条数
     */
    private static final int BATCH_SIZE = 200;

    /**
     * 查不到可见开关时的兜底值（不可见且不可售）
     */
    private static final SpuVisibility INVISIBLE = new SpuVisibility(false, false);

    private final VectorStoreGateway vectorStoreGateway;
    private final SpuIndexSourceApi spuIndexSourceApi;
    private final ClientVisibleGoodsApi clientVisibleGoodsApi;

    @Override
    public void indexProduct(Long spuId) {
        List<SpuPostDocument> docList = spuIndexSourceApi.listBySpuIds(List.of(spuId));
        if (docList.isEmpty()) {
            log.warn("商品不存在，跳过索引 spuId={}", spuId);
            return;
        }
        // 首次索引即带上可见性开关，避免新审核通过的商品要等一次刷新才对
        SpuVisibility visibility = resolveVisibility(spuId);
        SpuPostDocument doc = docList.get(0).withVisibility(visibility.clientVisible(), visibility.saleable());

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
        Long spuId = doc.spuId();
        try {
            String mainImageUrl = doc.mainImageUrl();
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
        // 文本点与主图点一并删除，避免图点残留成为检索命中却已下架的商品
        vectorStoreGateway.delete(AiCollectionEnum.SPU_POSTS.getCode(),
                List.of(String.valueOf(spuId), SpuPostDocument.imagePointIdOf(spuId)));
        log.info("商品索引已删除 spuId={}", spuId);
    }

    @Override
    public void refreshClientPayload(List<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        String collection = AiCollectionEnum.SPU_POSTS.getCode();
        List<Long> distinctList = spuIds.stream().filter(Objects::nonNull).distinct().toList();
        for (int i = 0; i < distinctList.size(); i += BATCH_SIZE) {
            List<Long> batch = distinctList.subList(i, Math.min(i + BATCH_SIZE, distinctList.size()));
            Map<Long, SpuVisibility> visibilityMap;
            try {
                visibilityMap = clientVisibleGoodsApi.queryVisibility(batch);
            } catch (Exception e) {
                log.warn("商品可见性查询失败，跳过本批 spuIds={}, {}", batch, e.getMessage());
                continue;
            }
            // 文本点与主图点共享元数据，同一开关组合的点合并成一次补丁下发
            Map<SpuVisibility, List<String>> groupedPointIds = new LinkedHashMap<>();
            for (Long spuId : batch) {
                SpuVisibility visibility = visibilityMap.getOrDefault(spuId, INVISIBLE);
                groupedPointIds.computeIfAbsent(visibility, key -> new ArrayList<>())
                        .addAll(List.of(String.valueOf(spuId), SpuPostDocument.imagePointIdOf(spuId)));
            }
            groupedPointIds.forEach((visibility, pointIds) -> patchVisibility(collection, visibility, pointIds));
        }
        log.info("商品可见开关刷新完成 spuIdCount={}", distinctList.size());
    }

    /**
     * 单个商品的可见开关（查询失败按不可见处理，不阻断索引）
     *
     * @param spuId 商品 ID
     * @return 可见开关，查询不到或查询失败返回不可见且不可售
     */
    private SpuVisibility resolveVisibility(Long spuId) {
        try {
            return clientVisibleGoodsApi.queryVisibility(List.of(spuId)).getOrDefault(spuId, INVISIBLE);
        } catch (Exception e) {
            log.warn("商品可见性查询失败，按不可见处理 spuId={}, {}", spuId, e.getMessage());
            return INVISIBLE;
        }
    }

    /**
     * 下发一组可见开关（同一组合的商品与文本、主图点共用一次补丁）
     *
     * @param collection 集合名
     * @param visibility 可见开关
     * @param pointIds   本组点标识，文本点与主图点各一
     */
    private void patchVisibility(String collection, SpuVisibility visibility, List<String> pointIds) {
        try {
            vectorStoreGateway.updateMetadata(collection, pointIds, Map.of(
                    "clientVisible", visibility.clientVisible(),
                    "spuSaleable", visibility.saleable()));
        } catch (Exception e) {
            log.warn("商品可见开关刷新失败 spuCount={}, {}", pointIds.size() / 2, e.getMessage());
        }
    }
}