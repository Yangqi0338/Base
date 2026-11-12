package com.newzkl.platform.base.biz.ai.domain.model;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCapability;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneSaveReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;

import java.util.Collection;
import java.util.Set;

/**
 * 场景配置 API 允许范围校验
 *
 * <p>保存/修改场景配置时按供应商接口能力逐项校验, 越界即拒;
 * 生图按电商策略图像生成接口校验宽高、张数与扩展配置, 生视频按电商展示视频接口校验图像约束与画幅分辨率</p>
 */
public final class AiModelSceneConfigValidator {

    /**
     * 场景图扩展配置允许的键
     */
    private static final Set<String> EXT_KEYS_SCENE = Set.of("peopleEnabled");

    private AiModelSceneConfigValidator() {
    }

    /**
     * 校验场景配置是否落在供应商 API 允许范围内
     *
     * <p>生图场景按电商策略图像生成接口校验能力参数, 生视频场景按电商展示视频接口校验图像约束与画幅分辨率</p>
     *
     * @param code  场景编码
     * @param scene 待保存的场景配置
     * @throws BusinessException 配置越界
     */
    public static void validate(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkInputImage(code, scene);
        checkFormats(code, scene.getSupportedFormats());
        checkSceneQuantity(code, scene);
        if (code.getModelType() == AiEnum.ModelType.VIDEO) {
            checkVideoScene(code, scene);
            return;
        }
        checkImageScene(code, scene);
    }

    // 生图与生视频共用的输入图约束: 单图大小与宽高范围
    private static void checkInputImage(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        boolean video = code.getModelType() == AiEnum.ModelType.VIDEO;
        int sizeKbMax = video
                ? AiModelSceneCapability.VIDEO_IMAGE_SIZE_KB_MAX : AiModelSceneCapability.IMAGE_SIZE_KB_MAX;
        int pixelMin = video
                ? AiModelSceneCapability.VIDEO_IMAGE_PIXEL_MIN : AiModelSceneCapability.IMAGE_PIXEL_MIN;
        if (scene.getInputImageSizeMaxKb() != null
                && scene.getInputImageSizeMaxKb() > sizeKbMax) {
            reject(code, "单张图大小上限不得超过 " + sizeKbMax + " KB");
        }
        checkLowerLimit(code, "单张图大小上限", scene.getInputImageSizeMaxKb(), 1);
        // 宽高下限是供应商硬约束, 配置值低于硬下限即等于放开该约束; 生图宽高还须落在 240~8000 内
        checkLowerLimit(code, "输入图宽度下限", scene.getInputImageWidthMin(), pixelMin);
        checkLowerLimit(code, "输入图高度下限", scene.getInputImageHeightMin(), pixelMin);
        checkUpperLimit(code, "输入图宽度下限", scene.getInputImageWidthMin(), AiModelSceneCapability.IMAGE_PIXEL_MAX);
        checkUpperLimit(code, "输入图高度下限", scene.getInputImageHeightMin(), AiModelSceneCapability.IMAGE_PIXEL_MAX);
        checkLowerLimit(code, "输入图宽度上限", scene.getInputImageWidthMax(), 1);
        checkLowerLimit(code, "输入图高度上限", scene.getInputImageHeightMax(), 1);
        checkUpperLimit(code, "输入图宽度上限", scene.getInputImageWidthMax(), AiModelSceneCapability.IMAGE_PIXEL_MAX);
        checkUpperLimit(code, "输入图高度上限", scene.getInputImageHeightMax(), AiModelSceneCapability.IMAGE_PIXEL_MAX);
        // 供应商要求输入图宽高比落在 1:8~8:1, 配置值大于硬上限即等于放开该约束
        checkLowerLimit(code, "输入图长短边比上限", scene.getInputImageRatioMax(), 1);
        checkUpperLimit(code, "输入图长短边比上限", scene.getInputImageRatioMax(),
                AiModelSceneCapability.IMAGE_RATIO_MAX);
    }

    // 数量与文本上限: 生图与生视频同口径
    private static void checkSceneQuantity(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkUpperLimit(code, "商品图数量上限", scene.getInputImageCount(),
                AiModelSceneCapability.inputImageCountMax(code));
        checkLowerLimit(code, "商品图数量上限", scene.getInputImageCount(), 1);
        checkUpperLimit(code, "描述字符数上限", scene.getDescriptionLimit(),
                AiModelSceneCapability.textLimitMax(code));
        checkLowerLimit(code, "描述字符数上限", scene.getDescriptionLimit(), 1);
    }

    // 生视频场景专有: 画幅分辨率子集; 单次仅出一条视频, 不支持出图数量与扩展配置
    private static void checkVideoScene(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkOptions(code, "出视频画幅", scene.getRatios(), AiModelSceneCapability.ratios(code));
        checkOptions(code, "出视频分辨率", scene.getResolutions(), AiModelSceneCapability.resolutions(code));
        if (scene.getOutputCountLimit() != null) {
            reject(code, "生视频场景不支持出图数量上限");
        }
        if (StrUtil.isNotBlank(scene.getExt())) {
            reject(code, "生视频场景不支持扩展配置");
        }
    }

    // 生图场景专有: 画幅/分辨率/扩展配置通用校验后, 按场景校验出图数量与宽高
    private static void checkImageScene(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkOptions(code, "出图画幅", scene.getRatios(), AiModelSceneCapability.ratios(code));
        checkOptions(code, "出图分辨率", scene.getResolutions(), AiModelSceneCapability.resolutions(code));
        checkExt(code, scene.getExt());
        switch (code) {
            case WHITE_BG -> checkWhiteBg(code, scene);
            case SCENE -> checkSceneImage(code, scene);
            case MAIN_IMAGE_SET -> checkFixedOutputCount(code, scene, AiModelSceneCapability.MAIN_IMAGE_SET_OUTPUT_COUNT);
            case DETAIL_PAGE_SET -> checkFixedOutputCount(code, scene, AiModelSceneCapability.DETAIL_PAGE_SET_OUTPUT_COUNT);
            case IMAGE_DESIGN -> checkImageDesign(code, scene);
            default -> {
            }
        }
        checkOutputSizeColumns(code, scene);
    }

    // 白底图: 恒出 1 张, 供应商固定, 无出图数量概念; 接口只认宽高须配出图比例
    private static void checkWhiteBg(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        if (scene.getOutputCountLimit() != null || scene.getOutputCountMin() != null) {
            reject(code, "白底图固定产出 1 张, 不支持出图数量上下限");
        }
        checkRatioRequired(code, scene);
    }

    // 场景图: 套图张数 1~5, 宽高列可配且不得越过供应商硬约束, 扩展配置仅人群策略开关
    private static void checkSceneImage(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkUpperLimit(code, "出图数量上限", scene.getOutputCountLimit(),
                AiModelSceneCapability.outputCountMax(code));
        checkLowerLimit(code, "出图数量上限", scene.getOutputCountLimit(), 1);
        checkOutputCountMin(code, scene);
        checkRatioRequired(code, scene);
    }

    // 图片设计: 单次固定产出 1 张, 须配置出图比例; 文本长度与输入图数量走通用上限
    private static void checkImageDesign(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkFixedOutputCount(code, scene, 1);
        checkRatioRequired(code, scene);
    }

    // 出图数量下限: 为空跳过, 越界或大于上限即拒
    private static void checkOutputCountMin(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkLowerLimit(code, "出图数量下限", scene.getOutputCountMin(), 1);
        checkUpperLimit(code, "出图数量下限", scene.getOutputCountMin(), AiModelSceneCapability.outputCountMax(code));
        if (scene.getOutputCountMin() != null && scene.getOutputCountLimit() != null
                && scene.getOutputCountMin() > scene.getOutputCountLimit()) {
            reject(code, "出图数量下限不得大于上限");
        }
    }

    // 出图比例必备: 供应商这两个接口只认宽高, 缺比例则提交前无法换算
    private static void checkRatioRequired(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        if (scene.getRatios() == null || scene.getRatios().isEmpty()) {
            reject(code, code.getValue() + "须配置出图比例");
        }
    }

    // 固定产出场景: 主图套图与详情页套图恒出 5 张, 上下限配了就必须等于固定值
    private static void checkFixedOutputCount(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene, int expected) {
        if (scene.getOutputCountLimit() != null && scene.getOutputCountLimit() != expected) {
            reject(code, code.getValue() + "固定产出 " + expected + " 张");
        }
        if (scene.getOutputCountMin() != null && scene.getOutputCountMin() != expected) {
            reject(code, code.getValue() + "固定产出 " + expected + " 张");
        }
    }

    // 输出宽高与比例列: 所有生图场景统一适用, 配置须落在供应商允许范围内
    private static void checkOutputSizeColumns(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkLowerLimit(code, "出图宽度下限", scene.getOutputWidthMin(), AiModelSceneCapability.OUTPUT_SIZE_MIN);
        checkUpperLimit(code, "出图宽度下限", scene.getOutputWidthMin(), AiModelSceneCapability.OUTPUT_SIZE_MAX);
        checkLowerLimit(code, "出图宽度上限", scene.getOutputWidthMax(), AiModelSceneCapability.OUTPUT_SIZE_MIN);
        checkUpperLimit(code, "出图宽度上限", scene.getOutputWidthMax(), AiModelSceneCapability.OUTPUT_SIZE_MAX);
        checkLowerLimit(code, "出图高度下限", scene.getOutputHeightMin(), AiModelSceneCapability.OUTPUT_SIZE_MIN);
        checkUpperLimit(code, "出图高度下限", scene.getOutputHeightMin(), AiModelSceneCapability.OUTPUT_SIZE_MAX);
        checkLowerLimit(code, "出图高度上限", scene.getOutputHeightMax(), AiModelSceneCapability.OUTPUT_SIZE_MIN);
        checkUpperLimit(code, "出图高度上限", scene.getOutputHeightMax(), AiModelSceneCapability.OUTPUT_SIZE_MAX);
        // 供应商要求出图宽高比落在 1:8~8:1, 与输入图同口径
        checkLowerLimit(code, "出图长短边比上限", scene.getOutputRatioMax(), 1);
        checkUpperLimit(code, "出图长短边比上限", scene.getOutputRatioMax(), AiModelSceneCapability.IMAGE_RATIO_MAX);
    }

    // 数值上限: 为空跳过, 超上限拒绝
    private static void checkUpperLimit(AiEnum.ModelSceneCode code, String label, Integer value, int max) {
        if (value != null && value > max) {
            reject(code, label + "不得超过 " + max);
        }
    }

    // 数值下限: 为空跳过, 低于 min 拒绝(领域侧兜底, 不单靠 Bean Validation)
    private static void checkLowerLimit(AiEnum.ModelSceneCode code, String label, Integer value, int min) {
        if (value != null && value < min) {
            reject(code, label + "不得小于 " + min);
        }
    }

    // 格式: 非空时须为该场景类型允许集合的子集
    private static void checkFormats(AiEnum.ModelSceneCode code, Collection<String> formats) {
        if (formats == null || formats.isEmpty()) {
            return;
        }
        Set<String> allowed = code.getModelType() == AiEnum.ModelType.VIDEO
                ? AiModelSceneCapability.FORMATS_VIDEO : AiModelSceneCapability.FORMATS_IMAGE;
        if (!allowed.containsAll(formats)) {
            reject(code, "输入图格式仅支持 " + allowed);
        }
    }

    // 选项集合: 不支持该场景时必须为空, 支持时须为允许集合的子集
    private static void checkOptions(AiEnum.ModelSceneCode code, String label,
                                     Collection<String> values, Set<String> allowed) {
        if (values == null || values.isEmpty()) {
            return;
        }
        if (allowed.isEmpty()) {
            reject(code, code.getValue() + "不支持" + label);
        }
        if (!allowed.containsAll(values)) {
            reject(code, label + "仅支持 " + allowed);
        }
    }

    // 扩展配置: 仅场景图支持人群策略开关, 其余生图场景不支持扩展配置
    private static void checkExt(AiEnum.ModelSceneCode code, String ext) {
        if (StrUtil.isBlank(ext)) {
            return;
        }
        if (code != AiEnum.ModelSceneCode.SCENE) {
            reject(code, code.getValue() + "不支持扩展配置");
        }
        JSONObject json;
        try {
            json = JSONUtil.parseObj(ext);
        } catch (Exception e) {
            reject(code, "扩展配置不是合法 JSON 对象");
            return;
        }
        if (!EXT_KEYS_SCENE.containsAll(json.keySet())) {
            reject(code, "扩展配置包含不支持的键 " + json.keySet());
        }
    }

    // 统一越界异常
    private static void reject(AiEnum.ModelSceneCode code, String detail) {
        ThrowsException.exception(BaseErrorCode.PARAM.getCode(), "场景配置越界: " + code.getValue() + " " + detail);
    }
}
