package com.newzkl.platform.base.biz.ai.model.template;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提示词模板关联素材视频
 */
@Data
public class PromptTemplateVideoVO {

    /**
     * 素材视频地址
     */
    @NotBlank
    @Size(max = 512)
    private String url;

    /**
     * 素材视频封面图地址
     * @ext 选填, 未配置时为空
     */
    @Size(max = 512)
    private String coverUrl;
}
