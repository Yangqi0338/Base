package com.newzkl.platform.base.biz.ai.model.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 模型配置内部数据
 */
@Data
@Builder
public class AiModelDTO {

    /**
     * 模型 ID
     */
    private Long id;

    /**
     * 模型编码
     */
    private String modelCode;

    /**
     * 模型名称
     */
    private String modelName;

    /**
     * 供应商代码
     * @ext 模型归属的供应商通道标识
     */
    private String providerCode;

    /**
     * 模型能力类型
     */
    private AiEnum.ModelType modelType;

    /**
     * 模型运行状态
     * @ext 取 AiEnum.ModelStatus 状态码
     */
    private Integer status;

    /**
     * 模型图标
     */
    private String icon;

    /**
     * 场景配置列表
     */
    private List<AiModelSceneDTO> scenes;
}