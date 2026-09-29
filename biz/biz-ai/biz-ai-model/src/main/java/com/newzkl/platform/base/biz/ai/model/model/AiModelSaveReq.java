package com.newzkl.platform.base.biz.ai.model.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 平台保存模型及场景配置请求
 *
 * <p>模型与其场景配置一次整存, 以模型编码为幂等键: 命中已有记录转更新, 未命中新增; 场景编码须与模型能力类型匹配</p>
 */
public record AiModelSaveReq(
        /**
         * 模型编码
         * @ext 全平台唯一, 保存时作为幂等定位键
         */
        @NotBlank String modelCode,
        /**
         * 模型名称
         */
        @NotBlank String modelName,
        /**
         * 供应商代码
         * @ext 模型归属的供应商通道标识
         */
        @NotBlank String providerCode,
        /**
         * 模型能力类型
         */
        @NotNull AiModelType modelType,
        /**
         * 模型图标
         * @ext 空则不写入, 更新时保留原值
         */
        String icon,
        /**
         * 场景配置列表
         * @ext 至少一个, 编码须与模型能力类型匹配
         */
        @NotEmpty List<@Valid AiModelSceneSaveReq> scenes) {
}