package com.newzkl.platform.base.biz.ai.domain.agent.support;

import java.util.Map;

/**
 * 对外展示的商品单元（一个向量命中可展开为多条，如同一商品的多家渠道商在售）
 *
 * @param title        展示标题
 * @param categoryName 品类名
 * @param brandName    品牌名
 * @param priceText    价格展示文本（不含单位，如 30-80 或 50）
 * @param card         下发前端的商品卡（键与前端契约一致）
 * @author KC
 */
public record DisplayProduct(String title, String categoryName, String brandName,
                             String priceText, Map<String, Object> card) {
}