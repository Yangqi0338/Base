package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;

import java.util.List;

/**
 * AI 模型场景配置查询端口
 *
 * <p>面向生图/生视频发起链路提供模型与场景能力口径</p>
 */
public interface AiModelConfigApi {
    /**
     * 取可用图生视频场景
     * @param modelId 模型标识
     * @return 视频场景配置
     */
    AiModelSceneDTO requireVideoScene(Long modelId);

    /**
     * 查询可用的生图模型, 含各已启用场景
     *
     * @return 可用模型列表
     */
    List<AiModelConfigRes> availableImageModels();

    /**
     * 取生图场景配置, 模型与场景均需可用
     *
     * @param modelId   模型 ID
     * @param sceneCode 场景编码
     * @return 场景配置
     */
    AiModelSceneDTO requireImageScene(Long modelId, String sceneCode);
}
