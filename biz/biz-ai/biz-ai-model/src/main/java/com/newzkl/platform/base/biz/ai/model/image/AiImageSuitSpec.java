package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品详情页（商详套图）专属参数
 *
 * <p>从绘制请求/指令中拆出, 避免商详套图的类目与质量档位稀释通用字段</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageSuitSpec {

    /**
     * 商品类目
     */
    private AiEnum.ImageClassify imageContentType;

    /**
     * 生图质量档位
     */
    private AiEnum.ImageTaskQuality taskQuality;
}