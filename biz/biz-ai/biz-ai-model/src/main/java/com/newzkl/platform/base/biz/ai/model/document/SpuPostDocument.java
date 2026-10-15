package com.newzkl.platform.base.biz.ai.model.document;

import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 商品 SPU 文档实体（Qdrant collection: spu_posts）
 *
 * <p>只承载平台审核通过且在架的 SPU，商品对 C 端的可见性与市场归属由业务库在检索后判定，
 * 不写入向量元数据。仿 ES @Document 风格：实体字段定义即 schema，索引逻辑从字段驱动。</p>
 *
 * <p>字段分两类：</p>
 * <ul>
 *   <li>{@code @EmbedField} — 向量检索字段，生成 Embedding 的文本源</li>
 *   <li>{@code @MetaField}  — 元数据字段，不过 Embedding，用于过滤/展示</li>
 * </ul>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpuPostDocument {

    /**
     * 主图点 ID 后缀
     * @ext 与文本点 ID（裸 spuId）区分的约定标记
     */
    private static final String IMAGE_POINT_SUFFIX = "#img";

    // ==================== 向量检索字段（@EmbedField）====================

    /**
     * 商品标题
     */
    @EmbedField("商品标题")
    private String spuName;

    /**
     * 商品简介
     */
    @EmbedField("商品简介")
    private String spuDescription;

    /**
     * 商品卖点，逗号分隔
     */
    @EmbedField("商品卖点，逗号分隔")
    private String sellingPoints;

    /**
     * 商品类目名
     * @ext 用于语义匹配
     */
    @EmbedField("商品类目名，用于语义匹配")
    private String categoryName;

    /**
     * 商品参数摘要
     * @ext 规格/材质/尺寸拼接文本
     */
    @EmbedField("商品参数摘要，规格/材质/尺寸拼接文本")
    private String parameterSummary;

    // ==================== 元数据字段（@MetaField）====================

    /**
     * SPU ID，主键
     * @ext 也用作 Qdrant point ID
     */
    @MetaField(value = "SPU ID，主键，也用作 Qdrant point ID", id = true)
    private Long spuId;

    /**
     * 供应商账号 ID
     */
    @MetaField("供应商账号 ID")
    private Long supplierAccountId;

    /**
     * 类目 ID
     */
    @MetaField("类目 ID")
    private Long categoryId;

    /**
     * 品牌名
     */
    @MetaField("品牌名")
    private String brandName;

    /**
     * 销售价区间下限
     * @ext 单位分
     */
    @MetaField("销售价区间下限，单位：分")
    private Long salePriceMinCent;

    /**
     * 销售价区间上限
     * @ext 单位分
     */
    @MetaField("销售价区间上限，单位：分")
    private Long salePriceMaxCent;

    /**
     * 供货价区间下限
     * @ext 单位分
     */
    @MetaField("供货价区间下限，单位：分")
    private Long supplyPriceMinCent;

    /**
     * 供货价区间上限
     * @ext 单位分
     */
    @MetaField("供货价区间上限，单位：分")
    private Long supplyPriceMaxCent;

    /**
     * 商品主图 URL，单张主图
     */
    @MetaField("商品主图 URL，单张主图")
    private String mainImageUrl;

    /**
     * 索引入库时间
     */
    @MetaField("索引入库时间")
    private LocalDateTime indexedAt;

    /**
     * 拼接所有 @EmbedField 字段文本（用于生成 Embedding 向量）
     *
     * @return embedding 文本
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
     *
     * @return 元数据键值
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
        if (indexedAt != null) meta.put("indexedAt", indexedAt.toString());
        return meta;
    }

    /**
     * Qdrant point ID（用 spuId 字符串）
     *
     * @return 文本点标识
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
        return spuId + IMAGE_POINT_SUFFIX;
    }

    /**
     * 是否为主图点标识
     *
     * @param pointId 点标识
     * @return true 表示主图点
     */
    public static boolean isImagePointId(String pointId) {
        return pointId != null && pointId.endsWith(IMAGE_POINT_SUFFIX);
    }

    /**
     * 所属 collection 名
     *
     * @return collection 名
     */
    public String collection() {
        return AiCollectionEnum.SPU_POSTS.getCode();
    }
}
