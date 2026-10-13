package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiModelRepository;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCode;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelType;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI 模型场景配置查询端口实现
 */
@Component
@RequiredArgsConstructor
public class AiModelConfigApiImpl implements AiModelConfigApi {

    private final AiModelRepository repository;

    @Override
    public List<AiModelConfigRes> availableImageModels() {
        return repository.findRunningByType(AiModelType.IMAGE).getRecords().stream()
                .map(dto -> {
                    dto.setScenes(dto.getScenes().stream().filter(scene -> scene.getEnabled() == 1).toList());
                    return TransferUtils.transfer(dto, AiModelConfigRes.class);
                }).toList();
    }

    @Override
    public AiModelSceneDTO requireImageScene(Long modelId, String sceneCode) {
        AiModelSceneCode code;
        try {
            code = AiModelSceneCode.valueOf(sceneCode);
        } catch (IllegalArgumentException e) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "不支持的生图场景");
        }
        if (code.getModelType() != AiModelType.IMAGE) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "模型类型与生图场景不匹配");
        }
        return repository.findEnabledScene(modelId, code)
                .orElseThrow(() -> new PlatformException(BaseErrorCode.PARAM.getCode(), "生图场景未启用"));
    }

    @Override
    public AiModelSceneDTO requireVideoScene(Long modelId) {
        com.newzkl.platform.base.biz.ai.model.model.AiModelDTO model = repository.findById(modelId)
                .orElseThrow(() -> new PlatformException(BaseErrorCode.PARAM.getCode(), "视频模型不存在"));
        if (model.getModelType() != AiModelType.VIDEO) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "模型不是视频模型");
        }
        return repository.findEnabledScene(modelId, AiModelSceneCode.VIDEO_GENERATE)
                .orElseThrow(() -> new PlatformException(BaseErrorCode.PARAM.getCode(), "生视频场景未启用"));
    }
}
