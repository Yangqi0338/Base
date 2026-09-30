package com.newzkl.platform.base.biz.ai.model.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 模型场景配置内部数据
 */
@Data
@Builder
public class AiModelSceneDTO {

    /**
     * 场景配置 ID
     */
    private Long id;

    /**
     * 所属模型 ID
     */
    private Long modelId;

    /**
     * 场景编码
     * @ext 取 AiModelSceneCode 枚举名
     */
    private String sceneCode;

    /**
     * 场景名称
     */
    private String sceneName;

    /**
     * 是否启用
     * @ext 1 启用, 0 停用
     */
    private Integer enabled;

    /**
     * 输入图数量上限
     */
    private Integer inputImageCount;

    /**
     * 单张输入图大小上限
     * @ext 单位 MB
     */
    private Integer inputImageSizeMb;

    /**
     * 支持的输入图格式
     */
    private List<String> supportedFormats;

    /**
     * 商品描述字符数上限
     */
    private Integer descriptionLimit;

    /**
     * 支持的出图比例
     */
    private List<String> ratios;

    /**
     * 支持的出图分辨率
     */
    private List<String> resolutions;

    /**
     * 单次出图数量上限
     */
    private Integer outputCountLimit;

    /**
     * 最短时长
     * @ext 单位秒, 生视频场景使用
     */
    private Integer minDuration;

    /**
     * 最长时长
     * @ext 单位秒, 生视频场景使用
     */
    private Integer maxDuration;

    /**
     * 扩展配置
     * @ext 承载场景特有的补充参数
     */
    private String ext;
}