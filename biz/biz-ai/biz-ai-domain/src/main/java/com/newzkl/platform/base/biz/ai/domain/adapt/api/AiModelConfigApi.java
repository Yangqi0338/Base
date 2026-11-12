package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;

import java.util.Collection;
import java.util.List;
import java.util.Map;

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
     * 查询指定能力类型下运行中的模型, 含各已启用场景
     *
     * @param type 模型能力类型(生图/生视频)
     * @return 可用模型列表, 无可用模型返回空列表
     */
    List<AiModelConfigRes> availableModels(AiEnum.ModelType type);

    /**
     * 统计运行中的生成类模型数量(生图 + 生视频)
     *
     * @return 运行中模型总数, 无模型返回 0
     */
    int runningGenerationModelCount();

    /**
     * 按模型 ID 批量取模型名称
     *
     * @param ids 模型 ID 集合
     * @return 模型 ID 到名称的映射, 空入参返回空映射
     */
    Map<Long, String> modelNames(List<Long> ids);

    /**
     * 取生图场景配置, 模型与场景均需可用
     *
     * @param modelId   模型 ID
     * @param sceneCode 场景编码
     * @return 场景配置
     */
    AiModelSceneDTO requireImageScene(Long modelId, String sceneCode);

    /**
     * 取运行中的生图模型主体
     *
     * @param modelId 模型 ID
     * @return 模型主体(含模型编码与供应商代码)
     */
    AiModelDTO requireImageModel(Long modelId);
}
