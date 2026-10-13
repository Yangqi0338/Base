package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品换背景专属参数
 *
 * <p>从绘制请求/指令中拆出, 避免换背景的商品类目与背景来源稀释通用字段</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageBackgroundSpec {

    /**
     * 商品类目
     */
    private AiEnum.ImageClassify classifyId;

    /**
     * 文生背景提示词
     * @ext 换背景采用的背景描述, 上限 500 字符
     */
    private String prompt;
}