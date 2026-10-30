package com.newzkl.platform.base.biz.ai.domain.agent.support;

import com.newzkl.platform.base.common.core.ai.gateway.VectorStoreGateway;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 检索结果到展示单元与商品卡片的映射支撑（卡片字段、标题取值、价格换算与区间条件）
 *
 * <p>卡片字段与前端渲染约定一致，价格在对外展示用元、检索过滤用分</p>
 *
 * @author KC
 */
public final class ProductCardSupport {

    /**
     * 价格单位换算（元 ↔ 分）
     */
    private static final long PRICE_UNIT = 100L;

    /**
     * 标题退化截断长度（存量索引无商品名时的占位口径）
     */
    private static final int TITLE_MAX_LENGTH = 40;

    /**
     * 已推荐摘要分隔文案
     */
    private static final String RECOMMENDED_PREFIX = "\n已推荐：";

    /**
     * 已推荐标题连接符
     */
    private static final String RECOMMENDED_JOINER = "、";

    private ProductCardSupport() {
    }

    /**
     * 检索结果 → 商品卡片（默认一对一，价格按口径裁剪，仅输出该口径的区间与标签）
     *
     * @param results   检索结果（非空）
     * @param priceView 价格口径
     * @return 卡片列表（商品 ID / 名称 / 品类 / 品牌 / 主图 / 价格区间）
     */
    public static List<Map<String, Object>> toCards(List<VectorStoreGateway.VectorSearchResult> results,
                                                    PriceView priceView) {
        return results.stream().map(result -> toCard(result, priceView)).toList();
    }

    /**
     * 检索结果 → 展示单元（默认一个命中一条展示，价格按口径输出区间）
     *
     * @param results   检索结果（非空）
     * @param priceView 价格口径
     * @return 展示单元列表，顺序与入参一致
     */
    public static List<DisplayProduct> toDisplayProducts(List<VectorStoreGateway.VectorSearchResult> results,
                                                         PriceView priceView) {
        return results.stream().map(result -> new DisplayProduct(
                titleOf(result),
                LlmJsonSupport.str(result.metadata().get("categoryName")),
                LlmJsonSupport.str(result.metadata().get("brandName")),
                priceRangeText(result.metadata(), priceView),
                toCard(result, priceView)
        )).toList();
    }

    /**
     * 单个检索结果 → 商品卡片
     *
     * @param result    检索结果
     * @param priceView 价格口径
     * @return 卡片（商品 ID / 名称 / 品类 / 品牌 / 主图 / 价格区间）
     */
    public static Map<String, Object> toCard(VectorStoreGateway.VectorSearchResult result, PriceView priceView) {
        Map<String, Object> metadata = result.metadata();
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("spuId", metadata.get("spuId"));
        card.put("spuName", titleOf(result));
        card.put("categoryName", metadata.get("categoryName"));
        card.put("brandName", metadata.get("brandName"));
        card.put("priceMinCent", metadata.get(priceView.getMinField()));
        card.put("priceMaxCent", metadata.get(priceView.getMaxField()));
        card.put("priceLabel", priceView.getCardLabel());
        card.put("mainImageUrl", metadata.get("mainImageUrl"));
        return card;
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
     * 已推荐商品摘要（供下一轮 LLM 感知上轮结果，同一标题只出现一次）
     *
     * @param items 展示单元（非空）
     * @return 标题顿号拼接文本，带"已推荐"前缀
     */
    public static String recommendedSummaryOf(List<DisplayProduct> items) {
        return RECOMMENDED_PREFIX + items.stream().map(DisplayProduct::getTitle)
                .distinct()
                .collect(Collectors.joining(RECOMMENDED_JOINER));
    }

    /**
     * 价格过滤条件（区间相交：商品价格区间与用户价格区间有交集即命中）
     *
     * @param priceView 价格口径
     * @param minYuan   用户价格下限（元，可为空）
     * @param maxYuan   用户价格上限（元，可为空）
     * @return 过滤条件，用户未给价格时返回空 Map 表示不过滤
     */
    public static Map<String, Object> priceRangeFilter(PriceView priceView, Long minYuan, Long maxYuan) {
        Map<String, Object> filter = new LinkedHashMap<>();
        if (minYuan != null) {
            // 商品区间上限不低于用户下限，才可能与用户区间相交
            filter.put(priceView.getMaxField(), Map.of("$gte", minYuan * PRICE_UNIT));
        }
        if (maxYuan != null) {
            // 商品区间下限不高于用户上限，才可能与用户区间相交
            filter.put(priceView.getMinField(), Map.of("$lte", maxYuan * PRICE_UNIT));
        }
        return filter;
    }

    /**
     * 价格区间展示文本（分 → 元，单值不展示区间，缺值退化为横杠）
     *
     * @param metadata  检索元数据
     * @param priceView 价格口径
     * @return 展示文本，如 30-80 或 50
     */
    public static String priceRangeText(Map<String, Object> metadata, PriceView priceView) {
        String min = priceYuan(metadata.get(priceView.getMinField()));
        String max = priceYuan(metadata.get(priceView.getMaxField()));
        if ("-".equals(min)) {
            return max;
        }
        if ("-".equals(max)) {
            return min;
        }
        return min.equals(max) ? min : min + "-" + max;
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