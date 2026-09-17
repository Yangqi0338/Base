package com.newzkl.platform.base.biz.ai.model.shopping;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

/**
 * 购物导购对话响应
 *
 * @author KC
 */
@Data
public class ShoppingGuideRes implements Serializable {
    /** AI 回复（markdown 格式） */
    private String reply;
    /** 推荐商品列表 */
    private List<RecommendedProduct> products;

    @Data
    public static class RecommendedProduct implements Serializable {
        private Long spuId;
        private String title;
        private String categoryName;
        private Double score;
        /** 推荐理由 */
        private String reason;
    }
}
