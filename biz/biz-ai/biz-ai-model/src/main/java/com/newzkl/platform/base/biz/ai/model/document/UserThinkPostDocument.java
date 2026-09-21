package com.newzkl.platform.base.biz.ai.model.document;

import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;

import java.time.LocalDateTime;

/**
 * 用户想法/需求文档实体（Qdrant collection: user_think_posts）
 *
 * <p>仿 ES @Document 风格：字段定义即 schema，索引逻辑从字段驱动。</p>
 *
 * @author KC
 */
public record UserThinkPostDocument(

        // ==================== @EmbedField（向量检索字段）====================

        @EmbedField("用户搜索/浏览的关键词原文")
        String searchText,

        @EmbedField("用户偏好描述，由 AI 从行为数据聚合生成")
        String preferenceSummary,

        @EmbedField("关注的品类名，逗号分隔")
        String interestedCategories,

        @EmbedField("关注的品牌名，逗号分隔")
        String interestedBrands,

        // ==================== @MetaField（元数据字段）====================

        @MetaField(value = "账号 ID，主键，也用作 Qdrant point ID", id = true)
        Long accountId,

        @MetaField("身份（MEMBER/CHANNEL/SUPPLIER 等）")
        String identity,

        @MetaField("端（ADMIN/PARTNER/CHANNEL/SUPPLIER/MMT）")
        String client,

        @MetaField("搜索次数，权重因子")
        Integer searchCount,

        @MetaField("最近活跃时间")
        LocalDateTime lastActiveTime,

        @MetaField("索引入库时间")
        LocalDateTime indexedAt
) {

    public String toEmbeddingText() {
        StringBuilder sb = new StringBuilder();
        if (searchText != null) sb.append(searchText).append(" ");
        if (preferenceSummary != null) sb.append(preferenceSummary).append(" ");
        if (interestedCategories != null) sb.append(interestedCategories).append(" ");
        if (interestedBrands != null) sb.append(interestedBrands);
        return sb.toString().trim();
    }

    public java.util.Map<String, Object> toMetadata() {
        var meta = new java.util.LinkedHashMap<String, Object>();
        meta.put("accountId", accountId);
        if (identity != null) meta.put("identity", identity);
        if (client != null) meta.put("client", client);
        if (searchCount != null) meta.put("searchCount", searchCount);
        if (lastActiveTime != null) meta.put("lastActiveTime", lastActiveTime.toString());
        if (indexedAt != null) meta.put("indexedAt", indexedAt.toString());
        return meta;
    }

    public String pointId() { return String.valueOf(accountId); }
    public String collection() { return AiCollectionEnum.USER_THINK_POSTS.getCode(); }
}
