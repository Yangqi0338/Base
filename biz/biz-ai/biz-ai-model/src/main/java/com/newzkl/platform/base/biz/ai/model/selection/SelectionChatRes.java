package com.newzkl.platform.base.biz.ai.model.selection;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

/**
 * 选品助手对话响应
 *
 * @author KC
 */
@Data
public class SelectionChatRes implements Serializable {
    /** AI 回复 */
    private String reply;
    /** 推荐商品列表 */
    private List<RecommendedProduct> products;

    @Data
    public static class RecommendedProduct implements Serializable {
        private Long spuId;
        private String title;
        private String categoryName;
        private Double score;  // 相似度分数
    }
}