package com.newzkl.platform.base.biz.ai.domain.agent.support;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 对外展示的商品单元（一个向量命中可展开为多条，如同一商品的多家渠道商在售）
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DisplayProduct {

    /**
     * 展示标题
     */
    private String title;

    /**
     * 品类名
     */
    private String categoryName;

    /**
     * 品牌名
     */
    private String brandName;

    /**
     * 价格展示文本
     * @ext 不含单位，如 30-80 或 50
     */
    private String priceText;

    /**
     * 下发前端的商品卡
     * @ext 键与前端契约一致
     */
    private Map<String, Object> card;
}
