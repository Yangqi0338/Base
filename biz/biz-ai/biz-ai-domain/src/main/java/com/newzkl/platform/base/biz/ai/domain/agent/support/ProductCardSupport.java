package com.newzkl.platform.base.biz.ai.domain.agent.support;

import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 检索结果到商品卡片的映射支撑（卡片字段、标题取值、价格换算与区间条件）
 *
 * <p>卡片字段与前端渲染约定一致，价格在对外展示用元、检索过滤用分
 *
 * @author KC
 */
public final class ProductCardSupport {

    /** 价格单位换算（元 ↔ 分）
     */
    private static final long PRICE_UNIT = 100L;

    /** 标题退化截断长度（存量索引无商品名时的占位口径）
     */
    private static final int TITLE_MAX_LENGTH = 40;

    /** 已推荐摘要分隔文案
     */
    private static final String RECOMMENDED_PREFIX = "\n已推荐：";

    /** 已推荐标题连接符
     */
    private static final String RECOMMENDED_JOINER = "、";

    private ProductCardSupport() {
    }

    /**
     * 检索结果 → 商品卡片
     *
     * @param results 检索结果（非空）
     * @return 卡片列表（商品 ID / 名称 / 品类 / 品牌 / 售价分）
     */
    public static List<Map<String, Object>> toCards(List<VectorStoreGateway.VectorSearchResult> results) {
        return results.stream().map(r -> {
            Map<String, Object> metadata = r.metadata();
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("spuId", metadata.get("spuId"));
            card.put("spuName", titleOf(r));
            card.put("categoryName", metadata.get("categoryName"));
            card.put("brandName", metadata.get("brandName"));
            card.put("salePriceCent", metadata.get("salePriceCent"));
            card.put("mainImageUrl", metadata.get("mainImageUrl"));
            return card;
        }).toList();
    }

    /**
     * 商品标题（元数据优先，存量索引无商品名时退化截断检索文本占位）
     *
     * @param result 检索结果
     * @return 展示用标题
     */
    public static String titleOf(VectorStoreGateway.VectorSearchResult result) {
        Object name = result.metadata().get("spuName");
        if (name != null && !name.toString().isBlank()) {
            return name.toString();
        }
        return result.content() != null && result.content().length() > TITLE_MAX_LENGTH
                ? result.content().substring(0, TITLE_MAX_LENGTH) : String.valueOf(result.content());
    }

    /**
     * 已推荐商品摘要（供下一轮 LLM 感知上轮结果）
     *
     * @param results 检索结果（非空）
     * @return 标题顿号拼接文本，带"已推荐"前缀
     */
    public static String recommendedSummary(List<VectorStoreGateway.VectorSearchResult> results) {
        return RECOMMENDED_PREFIX + results.stream().map(ProductCardSupport::titleOf)
                .collect(Collectors.joining(RECOMMENDED_JOINER));
    }

    /**
     * 价格区间条件（元 → 分，返回检索过滤所需的上下界）
     *
     * @param minYuan 价格下限（元，可为空）
     * @param maxYuan 价格上限（元，可为空）
     * @return 区间条件，全空时返回空 Map 表示不过滤
     */
    public static Map<String, Object> priceRange(Long minYuan, Long maxYuan) {
        Map<String, Object> range = new LinkedHashMap<>();
        if (minYuan != null) {
            range.put("$gte", minYuan * PRICE_UNIT);
        }
        if (maxYuan != null) {
            range.put("$lte", maxYuan * PRICE_UNIT);
        }
        return range;
    }

    /**
     * 价格分 → 元展示文本
     *
     * @param cent 价格（单位分，可为空）
     * @return 元展示文本，非数字返回横杠占位
     */
    public static String priceYuan(Object cent) {
        if (cent instanceof Number n) {
            long yuan = n.longValue() / PRICE_UNIT;
            long fen = Math.abs(n.longValue() % PRICE_UNIT);
            return fen == 0 ? String.valueOf(yuan) : yuan + "." + String.format("%02d", fen);
        }
        return "-";
    }
}