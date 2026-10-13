package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品详情页（商详套图）专属参数
 *
 * <p>从绘制请求/指令中拆出, 避免商详套图的类目、质量档位与按类型张数稀释通用字段</p>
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

    /**
     * 商品首图张数
     * @ext 可选, 对应出图类型 imageType=1; 空表示不产出该类型
     */
    private Integer coverCount;

    /**
     * 商详套图张数
     * @ext 可选, 对应出图类型 imageType=5; 空表示不产出该类型
     */
    private Integer detailCount;
}