package com.newzkl.platform.base.biz.ai.model.image;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 白底图专属参数
 *
 * <p>从绘制请求/指令中拆出, 避免白底图的广告文案稀释通用字段</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageBackgroundSpec {

    /**
     * 广告文案
     * @ext 画面中想体现的文案、风格、色调及场景, 上限 500 字符
     */
    private String prompt;
}