package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiModelRepository;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 模型场景配置查询端口实现
 */
@Component
@RequiredArgsConstructor
public class AiModelConfigApiImpl implements AiModelConfigApi {

    private final AiModelRepository repository;

    @Override
    public List<AiModelConfigRes> availableModels(AiEnum.ModelType type) {
        return repository.findRunningByType(type).getRecords().stream()
                .map(dto -> {
                    dto.setScenes(dto.getScenes().stream().filter(scene -> scene.getEnabled() == 1).toList());
                    return TransferUtils.transfer(dto, AiModelConfigRes.class);
                }).toList();
    }

    @Override
    public int runningGenerationModelCount() {
        return repository.countRunningByType(AiEnum.ModelType.IMAGE)
                + repository.countRunningByType(AiEnum.ModelType.VIDEO);
    }

    @Override
    public AiModelSceneDTO requireImageScene(Long modelId, String sceneCode) {
        AiEnum.ModelSceneCode code;
        try {
            code = AiEnum.ModelSceneCode.valueOf(sceneCode);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(BaseErrorCode.PARAM.getCode(), "不支持的生图场景");
        }
        ThrowsException.isTrue(code.getModelType() != AiEnum.ModelType.IMAGE, BaseErrorCode.PARAM.getCode(), "模型类型与生图场景不匹配");
        return repository.findEnabledScene(modelId, code)
                .orElseThrow(() -> new BusinessException(BaseErrorCode.PARAM.getCode(), "生图场景未启用"));
    }

    @Override
    public Map<Long, String> modelNames(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return repository.listByIds(ids).stream()
                .filter(dto -> dto.getId() != null && dto.getModelName() != null)
                .collect(Collectors.toMap(AiModelDTO::getId, AiModelDTO::getModelName, (left, right) -> left));
    }

    @Override
    public AiModelSceneDTO requireVideoScene(Long modelId) {
        com.newzkl.platform.base.biz.ai.model.model.AiModelDTO model = repository.findById(modelId)
                .orElseThrow(() -> new BusinessException(BaseErrorCode.PARAM.getCode(), "视频模型不存在"));
        ThrowsException.isTrue(model.getModelType() != AiEnum.ModelType.VIDEO, BaseErrorCode.PARAM.getCode(), "模型不是视频模型");
        return repository.findEnabledScene(modelId, AiEnum.ModelSceneCode.VIDEO_GENERATE)
                .orElseThrow(() -> new BusinessException(BaseErrorCode.PARAM.getCode(), "生视频场景未启用"));
    }
}
