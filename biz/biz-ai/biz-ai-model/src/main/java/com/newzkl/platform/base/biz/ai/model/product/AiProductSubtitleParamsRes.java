package com.newzkl.platform.base.biz.ai.model.product;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品副标题与参数生成结果
 *
 * <p>只返回建议供前端填表，不落库</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiProductSubtitleParamsRes {

    /**
     * 建议副标题
     * @ext 无法从图片与主标题确认时为空字符串
     */
    private String subTitle;

    /**
     * 建议属性参数
     * @ext 无法确认时为空数组; 不属于销售规格
     */
    private List<AiProductParamVO> params;
}
