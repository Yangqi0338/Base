package com.newzkl.platform.base.biz.ai.model.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 平台保存模型及场景配置请求
 *
 * <p>以模型编码为幂等键: 命中已有记录转更新, 未命中新增; 场景按编码逐条合并, 有则更新无则插入,
 * 未提交的场景保持不变, 停用场景传 enabled=false; 场景编码须与模型能力类型匹配</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiModelSaveReq {

    /**
     * 模型编码
     * @ext 全平台唯一, 保存时作为幂等定位键
     */
    @NotBlank
    private String modelCode;

    /**
     * 模型名称
     */
    @NotBlank
    private String modelName;

    /**
     * 供应商代码
     * @ext 模型归属的供应商通道标识
     */
    @NotBlank
    private String providerCode;

    /**
     * 模型能力类型
     */
    @NotNull
    private AiEnum.ModelType modelType;

    /**
     * 模型图标
     * @ext 空则不写入, 更新时保留原值
     */
    private String icon;

    /**
     * 场景配置列表
     *
     * @ext 至少一个; 按场景编码逐条合并, 未提交的场景不处理; 编码须与模型能力类型匹配
     */
    @NotEmpty
    @Valid
    private List<AiModelSceneSaveReq> scenes;
}