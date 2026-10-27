package com.newzkl.platform.base.biz.ai.domain.model;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiModelRepository;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.model.AiModelDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelPageQuery;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSaveReq;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * AI 模型及场景配置领域服务
 *
 * <p>平台侧维护模型主数据与场景能力参数, 供生图/生视频发起时取用</p>
 */
@Service
@RequiredArgsConstructor
public class AiModelConfigDomain {

    private final AiModelRepository repository;

    /**
     * 分页查询模型及场景配置
     *
     * @param query 查询条件
     * @return 模型分页
     */
    public Page<AiModelConfigRes> page(AiModelPageQuery query) {
        return TransferUtils.transferPage(repository.page(query), AiModelConfigRes.class);
    }

    /**
     * 查询模型详情
     *
     * @param modelId 模型 ID
     * @return 模型及场景配置
     */
    public AiModelConfigRes detail(Long modelId) {
        return repository.findById(modelId)
                .map(dto -> TransferUtils.transfer(dto, AiModelConfigRes.class))
                .orElseThrow(() -> new BusinessException(BaseErrorCode.NODATA.getCode(), "模型记录不存在"));
    }

    /**
     * 查询全部 AI 使用场景
     *
     * @return 场景字典, 取场景编码枚举全集, 与保存校验口径一致
     */
    public List<AiModelSceneRes> sceneList() {
        return Arrays.stream(AiEnum.ModelSceneCode.values())
                .map(code -> new AiModelSceneRes(code.name(), code.getValue(), code.getModelType()))
                .toList();
    }

    /**
     * 保存模型及其场景配置
     *
     * <p>以模型编码为幂等键: 命中已有记录转更新, 未命中新增, 支撑配置反复导入;
     * 场景按编码逐条合并, 未提交的场景保持不变; 保存前校验场景编码与模型能力类型匹配,
     * 并按供应商图片/视频 API 允许范围校验场景能力参数, 越界即拒</p>
     *
     * @param req 保存请求
     * @return 模型 ID
     */
    public Long save(AiModelSaveReq req) {
        // 保存不接受客户端主键, 一律按编码定位: 命中转更新, 未命中新增
        Long modelId = repository.findByCode(req.getModelCode()).map(AiModelDTO::getId).orElse(null);
        AiModelDTO.AiModelDTOBuilder builder = AiModelDTO.builder()
                .id(modelId).modelCode(req.getModelCode()).modelName(req.getModelName())
                .providerCode(req.getProviderCode()).modelType(req.getModelType()).icon(req.getIcon());
        AiModelDTO model = builder.scenes(req.getScenes().stream().map(scene -> {
            AiEnum.ModelSceneCode code = parseScene(scene.getSceneCode());
            ThrowsException.isTrue(code.getModelType() != req.getModelType(), BaseErrorCode.PARAM.getCode(), "模型类型与场景不匹配");
            AiModelSceneConfigValidator.validate(code, scene);
            return AiModelSceneDTO.builder().sceneCode(code.name()).sceneName(scene.getSceneName())
                    .enabled(Boolean.TRUE.equals(scene.getEnabled()) ? 1 : 0)
                    .inputImageCount(scene.getInputImageCount()).inputImageSizeMaxKb(scene.getInputImageSizeMaxKb())
                    .inputImageWidthMin(scene.getInputImageWidthMin())
                    .inputImageWidthMax(scene.getInputImageWidthMax())
                    .inputImageHeightMin(scene.getInputImageHeightMin())
                    .inputImageHeightMax(scene.getInputImageHeightMax())
                    .inputImageRatioMax(scene.getInputImageRatioMax())
                    .supportedFormats(scene.getSupportedFormats()).descriptionLimit(scene.getDescriptionLimit())
                    .scenePrompt(scene.getScenePrompt())
                    .ratios(scene.getRatios()).resolutions(scene.getResolutions())
                    .outputCountLimit(scene.getOutputCountLimit())
                    .outputCountMin(scene.getOutputCountMin())
                    .outputWidthMin(scene.getOutputWidthMin())
                    .outputWidthMax(scene.getOutputWidthMax())
                    .outputHeightMin(scene.getOutputHeightMin())
                    .outputHeightMax(scene.getOutputHeightMax())
                    .outputRatioMax(scene.getOutputRatioMax())
                    .ext(scene.getExt()).build();
        }).toList()).build();
        return repository.save(model);
    }

    private AiEnum.ModelSceneCode parseScene(String code) {
        try {
            return Arrays.stream(AiEnum.ModelSceneCode.values())
                    .filter(item -> item.name().equals(code))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(BaseErrorCode.PARAM.getCode(), "不支持的模型场景");
        }
    }
}