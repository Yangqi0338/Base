package com.newzkl.platform.base.biz.ai.model.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 模型业务场景编码
 *
 * <p>模型按能力类型挂载场景, 任务发起时按编码取对应场景能力参数</p>
 */
@Getter
@AllArgsConstructor
public enum AiModelSceneCode {

    /** 白底图: 商品白底主图生成 */
    WHITE_BG("白底图", AiModelType.IMAGE),
    /** 场景图: 商品置于真实/创意场景 */
    SCENE("场景图", AiModelType.IMAGE),
    /** 商品套图: 一次任务拆出主图/详情图组合 */
    SUIT("商品套图", AiModelType.IMAGE),
    /** 图生视频: 商品图生成视频物料 */
    VIDEO_GENERATE("图生视频", AiModelType.VIDEO);

    /**
     * 场景展示名
     */
    private final String value;

    /**
     * 场景所属模型能力类型
     */
    private final AiModelType modelType;
}