package com.newzkl.platform.base.biz.ai.model.document;

import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品 SPU 文档实体（Qdrant collection: spu_posts）
 *
 * <p>商品审核通过后，异步将商品维度数据 Embedding 入向量库，供选品助手向量检索。
 * 仿 ES @Document 风格：实体字段定义即 schema，索引逻辑从字段驱动。</p>
 *
 * <p>字段分两类：</p>
 * <ul>
 *   <li>{@code @EmbedField} — 向量检索字段，生成 Embedding 的文本源</li>
 *   <li>{@code @MetaField}  — 元数据字段，不过 Embedding，用于过滤/展示</li>
 * </ul>
 *
 * @author KC
 */
public record SpuPostDocument(

        // ==================== 向量检索字段（@EmbedField）====================

        @EmbedField("商品标题")
        String spuName,

        @EmbedField("商品简介")
        String spuDescription,

        @EmbedField("商品卖点，逗号分隔")
        String sellingPoints,

        @EmbedField("商品类目名，用于语义匹配")
        String categoryName,

        @EmbedField("商品参数摘要，规格/材质/尺寸拼接文本")
        String parameterSummary,

        // ==================== 元数据字段（@MetaField）====================

        @MetaField(value = "SPU ID，主键，也用作 Qdrant point ID", id = true)
        Long spuId,

        @MetaField("供应商账号 ID")
        Long supplierAccountId,

        @MetaField("类目 ID")
        Long categoryId,

        @MetaField("品牌名")
        String brandName,

        @MetaField("销售价区间下限，单位：分")
        Long salePriceMinCent,

        @MetaField("销售价区间上限，单位：分")
        Long salePriceMaxCent,

        @MetaField("供货价区间下限，单位：分")
        Long supplyPriceMinCent,

        @MetaField("供货价区间上限，单位：分")
        Long supplyPriceMaxCent,

        @MetaField("商品主图 URL，单张主图")
        String mainImageUrl,

        @MetaField("审核通过时间")
        LocalDateTime auditPassTime,

        @MetaField("索引入库时间")
        LocalDateTime indexedAt,

        @MetaField("C 端是否可见（存在渠道商已上架且商品未下架）")
        Boolean clientVisible,

        @MetaField("商品是否未下架（未被平台或供应商下架）")
        Boolean spuSaleable
) {

    /**
     * 拼接所有 @EmbedField 字段文本（用于生成 Embedding 向量）
     */
    public String toEmbeddingText() {
        StringBuilder sb = new StringBuilder();
        if (spuName != null) sb.append(spuName).append(" ");
        if (spuDescription != null) sb.append(spuDescription).append(" ");
        if (sellingPoints != null) sb.append(sellingPoints).append(" ");
        if (categoryName != null) sb.append(categoryName).append(" ");
        if (parameterSummary != null) sb.append(parameterSummary);
        return sb.toString().trim();
    }

    /**
     * 提取 @MetaField 字段作为 Qdrant payload（不过 Embedding，用于过滤/展示）
     */
    public java.util.Map<String, Object> toMetadata() {
        var meta = new java.util.LinkedHashMap<String, Object>();
        meta.put("spuId", spuId);
        meta.put("supplierAccountId", supplierAccountId);
        meta.put("categoryId", categoryId);
        if (spuName != null) meta.put("spuName", spuName);
        if (categoryName != null) meta.put("categoryName", categoryName);
        if (brandName != null) meta.put("brandName", brandName);
        if (salePriceMinCent != null) meta.put("salePriceMinCent", salePriceMinCent);
        if (salePriceMaxCent != null) meta.put("salePriceMaxCent", salePriceMaxCent);
        if (supplyPriceMinCent != null) meta.put("supplyPriceMinCent", supplyPriceMinCent);
        if (supplyPriceMaxCent != null) meta.put("supplyPriceMaxCent", supplyPriceMaxCent);
        if (mainImageUrl != null && !mainImageUrl.isBlank()) meta.put("mainImageUrl", mainImageUrl);
        if (auditPassTime != null) meta.put("auditPassTime", auditPassTime.toString());
        if (indexedAt != null) meta.put("indexedAt", indexedAt.toString());
        // 可见开关恒写：存量点缺该字段时不会被过滤命中，语义等同不可见
        meta.put("clientVisible", clientVisible != null && clientVisible);
        meta.put("spuSaleable", spuSaleable != null && spuSaleable);
        return meta;
    }

    /**
     * 补充可见性开关（商品自身字段不变时使用，避免调用方重建整份文档）
     *
     * @param clientVisible 是否对 C 端可见
     * @param spuSaleable   商品是否未下架
     * @return 补充后的商品文档
     */
    public SpuPostDocument withVisibility(Boolean clientVisible, Boolean spuSaleable) {
        return new SpuPostDocument(spuName, spuDescription, sellingPoints, categoryName, parameterSummary,
                spuId, supplierAccountId, categoryId, brandName,
                salePriceMinCent, salePriceMaxCent, supplyPriceMinCent, supplyPriceMaxCent,
                mainImageUrl, auditPassTime, indexedAt, clientVisible, spuSaleable);
    }

    /**
     * Qdrant point ID（用 spuId 字符串）
     */
    public String pointId() {
        return String.valueOf(spuId);
    }

    /**
     * 主图 point ID（与文本点 ID 区分，避免派生 UUID 相同覆盖文本向量）
     *
     * @return 主图 point 标识
     */
    public String imagePointId() {
        return imagePointIdOf(spuId);
    }

    /**
     * 按商品 ID 计算主图 point 标识（供按 ID 删除等无实体场景复用）
     *
     * @param spuId 商品 ID
     * @return 主图 point 标识
     */
    public static String imagePointIdOf(Long spuId) {
        return spuId + "#img";
    }

    /**
     * 所属 collection 名
     */
    public String collection() {
        return AiCollectionEnum.SPU_POSTS.getCode();
    }
}
