package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.ClientVisibleGoodsApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuIndexSourceApi;
import com.newzkl.platform.base.biz.ai.infrastructure.support.QiniuImageSupport;
import com.newzkl.platform.base.biz.ai.model.document.SpuPostDocument;
import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;
import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import cn.hutool.core.collection.CollUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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
        SpuPostDocument doc = docList.get(0).withVisibility(isClientVisible(spuId), isSpuSaleable(spuId));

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
            Set<Long> visibleIds;
            Set<Long> saleableIds;
            try {
                visibleIds = new HashSet<>(clientVisibleGoodsApi.queryVisibleSpuIds(batch));
                saleableIds = new HashSet<>(clientVisibleGoodsApi.querySaleableSpuIds(batch));
            } catch (Exception e) {
                log.warn("商品可见性查询失败，跳过本批 spuIds={}, {}", batch, e.getMessage());
                continue;
            }
            for (Long spuId : batch) {
                try {
                    // 文本点与主图点共享元数据，两个点必须同时打补丁
                    vectorStoreGateway.updateMetadata(collection,
                            List.of(String.valueOf(spuId), SpuPostDocument.imagePointIdOf(spuId)),
                            Map.of("clientVisible", visibleIds.contains(spuId),
                                    "spuSaleable", saleableIds.contains(spuId)));
                } catch (Exception e) {
                    log.warn("商品可见开关刷新失败 spuId={}, {}", spuId, e.getMessage());
                }
            }
        }
        log.info("商品可见开关刷新完成 spuIdCount={}", distinctList.size());
    }

    /**
     * 单个商品的 C 端可见判定
     *
     * @param spuId 商品 ID
     * @return 是否对 C 端可见，查询失败按不可见处理
     */
    private boolean isClientVisible(Long spuId) {
        try {
            return clientVisibleGoodsApi.queryVisibleSpuIds(List.of(spuId)).contains(spuId);
        } catch (Exception e) {
            log.warn("商品可见性查询失败，按不可见处理 spuId={}, {}", spuId, e.getMessage());
            return false;
        }
    }

    /**
     * 单个商品的未下架判定
     *
     * @param spuId 商品 ID
     * @return 是否未被下架，查询失败按已下架处理
     */
    private boolean isSpuSaleable(Long spuId) {
        try {
            return clientVisibleGoodsApi.querySaleableSpuIds(List.of(spuId)).contains(spuId);
        } catch (Exception e) {
            log.warn("商品在售状态查询失败，按已下架处理 spuId={}, {}", spuId, e.getMessage());
            return false;
        }
    }
}