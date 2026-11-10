package com.newzkl.platform.base.biz.ai.model.product;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品标题生成结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiProductGenerateRes {

    /**
     * 推荐标题
     * @ext 固定 3 条, 互不重复
     */
    private List<String> titles;
}
