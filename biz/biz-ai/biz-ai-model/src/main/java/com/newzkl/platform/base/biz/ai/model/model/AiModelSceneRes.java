package com.newzkl.platform.base.biz.ai.model.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 使用场景字典项
 *
 * <p>平台侧配置模型与提示词时按此清单选择关联场景</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiModelSceneRes {

    /**
     * 场景编码
     * @ext 取 AiEnum.ModelSceneCode 枚举名, 关联场景时提交该值
     */
    private String sceneCode;

    /**
     * 场景展示名
     */
    private String sceneName;

    /**
     * 场景所属模型能力类型
     * @ext 提示词模板类型须与其匹配: IMAGE_PROMPT 取 IMAGE, VIDEO_PROMPT 取 VIDEO
     */
    private AiEnum.ModelType modelType;
}