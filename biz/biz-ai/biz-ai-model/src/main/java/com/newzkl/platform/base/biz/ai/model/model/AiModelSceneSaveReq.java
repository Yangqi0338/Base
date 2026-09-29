package com.newzkl.platform.base.biz.ai.model.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 模型场景配置请求
 *
 * <p>随模型整体保存, 按场景编码区分生图与生视频能力参数</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiModelSceneSaveReq {

    /**
     * 场景编码
     * @ext 取 AiModelSceneCode 枚举名
     */
    @NotBlank
    private String sceneCode;

    /**
     * 场景名称
     */
    @NotBlank
    private String sceneName;

    /**
     * 是否启用
     * @ext 传 false 停用, 停用后不参与生成
     */
    @NotNull
    private Boolean enabled;

    /**
     * 输入图数量上限
     */
    @Min(1)
    private Integer inputImageCount;

    /**
     * 单张输入图大小上限
     * @ext 单位 MB
     */
    @Min(1)
    @Max(30)
    private Integer inputImageSizeMb;

    /**
     * 支持的输入图格式
     * @ext 空不限
     */
    private List<String> supportedFormats;

    /**
     * 商品描述字符数上限
     */
    @Min(1)
    private Integer descriptionLimit;

    /**
     * 支持的出图比例
     * @ext 空不限
     */
    private List<String> ratios;

    /**
     * 支持的出图分辨率
     * @ext 空不限
     */
    private List<String> resolutions;

    /**
     * 单次出图数量上限
     */
    @Min(1)
    private Integer outputCountLimit;

    /**
     * 最短时长
     * @ext 单位秒, 生视频场景使用
     */
    @Min(1)
    private Integer minDuration;

    /**
     * 最长时长
     * @ext 单位秒, 生视频场景使用
     */
    @Min(1)
    private Integer maxDuration;

    /**
     * 扩展配置
     * @ext JSON 对象字符串
     */
    private String ext;
}