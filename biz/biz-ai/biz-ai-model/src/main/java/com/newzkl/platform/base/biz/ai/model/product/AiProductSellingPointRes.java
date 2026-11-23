package com.newzkl.platform.base.biz.ai.model.product;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品卖点生成结果
 *
 * <p>只返回建议供前端展示与选择, 不落库</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiProductSellingPointRes {

    /**
     * 卖点短标签
     * @ext 最多 5 条, 每条不超过 10 字; 无法提炼时为空数组
     */
    private List<String> sellingPoints;
}
