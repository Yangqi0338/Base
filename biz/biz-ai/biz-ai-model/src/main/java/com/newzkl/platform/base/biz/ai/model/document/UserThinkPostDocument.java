package com.newzkl.platform.base.biz.ai.model.document;

import com.newzkl.platform.base.common.core.ai.model.enums.AiCollectionEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户想法/需求文档实体（Qdrant collection: user_think_posts）
 *
 * <p>仿 ES @Document 风格：字段定义即 schema，索引逻辑从字段驱动。</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserThinkPostDocument {

    // ==================== @EmbedField（向量检索字段）====================

    /**
     * 用户搜索/浏览的关键词原文
     */
    @EmbedField("用户搜索/浏览的关键词原文")
    private String searchText;

    /**
     * 用户偏好描述
     * @ext 由 AI 从行为数据聚合生成
     */
    @EmbedField("用户偏好描述，由 AI 从行为数据聚合生成")
    private String preferenceSummary;

    /**
     * 关注的品类名，逗号分隔
     */
    @EmbedField("关注的品类名，逗号分隔")
    private String interestedCategories;

    /**
     * 关注的品牌名，逗号分隔
     */
    @EmbedField("关注的品牌名，逗号分隔")
    private String interestedBrands;

    // ==================== @MetaField（元数据字段）====================

    /**
     * 账号 ID，主键
     * @ext 也用作向量点 ID
     */
    @MetaField(value = "账号 ID，主键，也用作 Qdrant point ID", id = true)
    private Long accountId;

    /**
     * 身份
     * @ext 取值 MEMBER/CHANNEL/SUPPLIER 等
     */
    @MetaField("身份（MEMBER/CHANNEL/SUPPLIER 等）")
    private String identity;

    /**
     * 端
     * @ext 取值 ADMIN/PARTNER/CHANNEL/SUPPLIER/MMT
     */
    @MetaField("端（ADMIN/PARTNER/CHANNEL/SUPPLIER/MMT）")
    private String client;

    /**
     * 搜索次数
     * @ext 权重因子
     */
    @MetaField("搜索次数，权重因子")
    private Integer searchCount;

    /**
     * 最近活跃时间
     */
    @MetaField("最近活跃时间")
    private LocalDateTime lastActiveTime;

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
        if (searchText != null) sb.append(searchText).append(" ");
        if (preferenceSummary != null) sb.append(preferenceSummary).append(" ");
        if (interestedCategories != null) sb.append(interestedCategories).append(" ");
        if (interestedBrands != null) sb.append(interestedBrands);
        return sb.toString().trim();
    }

    /**
     * 提取 @MetaField 字段作为 Qdrant payload（不过 Embedding，用于过滤/展示）
     *
     * @return 元数据键值
     */
    public Map<String, Object> toMetadata() {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("accountId", accountId);
        if (identity != null) meta.put("identity", identity);
        if (client != null) meta.put("client", client);
        if (searchCount != null) meta.put("searchCount", searchCount);
        if (lastActiveTime != null) meta.put("lastActiveTime", lastActiveTime.toString());
        if (indexedAt != null) meta.put("indexedAt", indexedAt.toString());
        return meta;
    }

    /**
     * Qdrant point ID（用 accountId 字符串）
     *
     * @return 文本点标识
     */
    public String pointId() {
        return String.valueOf(accountId);
    }

    /**
     * 所属 collection 名
     *
     * @return collection 名
     */
    public String collection() {
        return AiCollectionEnum.USER_THINK_POSTS.getCode();
    }
}
