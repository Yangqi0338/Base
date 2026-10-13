package com.newzkl.platform.base.biz.ai.domain.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCapability;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneSaveReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 场景配置 API 允许范围校验
 *
 * <p>保存/修改场景配置时按绘蛙接口能力逐项校验, 越界即拒; 生图按图片接口校验能力参数, 生视频按视频接口校验图像约束、比例分辨率与时长区间</p>
 */
public final class AiModelSceneConfigValidator {

    /**
     * 白底图扩展配置允许的键
     */
    private static final Set<String> EXT_KEYS_WHITE_BG = Set.of("supportedCategories");

    /**
     * 商品套图扩展配置允许的键
     */
    private static final Set<String> EXT_KEYS_SUIT = Set.of("supportedTaskQualities", "imageTypes");

    /**
     * 白底图商品类目码值全集
     */
    private static final Set<Integer> CATEGORY_CODES = Arrays.stream(AiEnum.ImageClassify.values())
            .map(AiEnum.ImageClassify::getCode).collect(Collectors.toUnmodifiableSet());

    private AiModelSceneConfigValidator() {
    }

    /**
     * 校验场景配置是否落在绘蛙 API 允许范围内
     *
     * <p>生图场景按绘蛙图片接口校验能力参数, 生视频场景按绘蛙视频接口校验图像约束、比例分辨率与时长区间</p>
     *
     * @param code  场景编码
     * @param scene 待保存的场景配置
     * @throws PlatformException 配置越界
     */
    public static void validate(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkInputImage(code, scene);
        checkFormats(code, scene.getSupportedFormats());
        if (code.getModelType() == AiEnum.ModelType.VIDEO) {
            checkVideoScene(code, scene);
            return;
        }
        checkImageScene(code, scene);
    }

    // 生图与生视频共用的输入图约束: 单图大小与输入分辨率下限
    private static void checkInputImage(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        if (scene.getInputImageSizeMaxKb() != null
                && scene.getInputImageSizeMaxKb() > AiModelSceneCapability.IMAGE_SIZE_KB_MAX) {
            reject(code, "单张图大小上限不得超过 " + AiModelSceneCapability.IMAGE_SIZE_KB_MAX + " KB");
        }
        checkLowerLimit(code, "单张图大小上限", scene.getInputImageSizeMaxKb(), 1);
        // 大小下限是绘蛙硬约束(不小于 20KB), 配置值低于 20 即等于放开该约束, 故下限取 20
        checkLowerLimit(code, "单张图大小下限", scene.getInputImageSizeMinKb(),
                AiModelSceneCapability.IMAGE_SIZE_KB_MIN);
        // 宽高下限是绘蛙硬约束(须大于 400), 配置值等于 400 即等于放开该约束, 故下界取 401
        checkLowerLimit(code, "输入图宽度下限", scene.getInputImageWidthMin(),
                AiModelSceneCapability.IMAGE_PIXEL_MIN);
        checkLowerLimit(code, "输入图高度下限", scene.getInputImageHeightMin(),
                AiModelSceneCapability.IMAGE_PIXEL_MIN);
        if (scene.getInputImageSizeMinKb() != null && scene.getInputImageSizeMaxKb() != null
                && scene.getInputImageSizeMinKb() >= scene.getInputImageSizeMaxKb()) {
            reject(code, "单张图大小下限必须小于上限");
        }
    }

    // 生图场景专有: 出图数量上限、比例分辨率子集、扩展配置
    private static void checkImageScene(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkSceneQuantity(code, scene);
        checkUpperLimit(code, "出图数量上限", scene.getOutputCountLimit(),
                AiModelSceneCapability.outputCountMax(code));
        checkLowerLimit(code, "出图数量上限", scene.getOutputCountLimit(), 1);
        checkOptions(code, "出图比例", scene.getRatios(), AiModelSceneCapability.ratios(code));
        checkOptions(code, "出图分辨率", scene.getResolutions(), AiModelSceneCapability.resolutions(code));
        checkExt(code, scene.getExt());
    }

    // 生视频场景专有: 比例分辨率子集、时长区间; 单次仅出一条视频, 不支持出图数量与扩展配置
    private static void checkVideoScene(AiEnum.ModelSceneCode code, AiModelSceneSaveReq scene) {
        checkSceneQuantity(code, scene);
        checkOptions(code, "出视频比例", scene.getRatios(), AiModelSceneCapability.ratios(code));
        checkOptions(code, "出视频分辨率", scene.getResolutions(), AiModelSceneCapability.resolutions(code));
        checkDuration(code, "视频时长下限", scene.getMinDuration());
        checkDuration(code, "视频时长上限", scene.getMaxDuration());
        if (scene.getOutputCountLimit() != null) {
            reject(code, "生视频场景不支持出图数量上限");
        }
        if (StrUtil.isNotBlank(scene.getExt())) {
            reject(code, "生视频场景不支持扩展配置");
        }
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

    // 视频时长须落在绘蛙视频接口允许区间
    private static void checkDuration(AiEnum.ModelSceneCode code, String label, Integer seconds) {
        if (seconds == null) {
            return;
        }
        if (seconds < AiModelSceneCapability.VIDEO_DURATION_MIN
                || seconds > AiModelSceneCapability.VIDEO_DURATION_MAX) {
            reject(code, label + "须为 " + AiModelSceneCapability.VIDEO_DURATION_MIN
                    + "~" + AiModelSceneCapability.VIDEO_DURATION_MAX + " 秒");
        }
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

    // 格式: 非空时须为允许集合的子集
    private static void checkFormats(AiEnum.ModelSceneCode code, Collection<String> formats) {
        if (formats == null || formats.isEmpty()) {
            return;
        }
        if (!AiModelSceneCapability.FORMATS.containsAll(formats)) {
            reject(code, "输入图格式仅支持 " + AiModelSceneCapability.FORMATS);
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

    // 扩展配置: 按场景校验键与码值
    private static void checkExt(AiEnum.ModelSceneCode code, String ext) {
        if (StrUtil.isBlank(ext)) {
            return;
        }
        if (code == AiEnum.ModelSceneCode.SCENE) {
            reject(code, "场景图不支持扩展配置");
        }
        JSONObject json;
        try {
            json = JSONUtil.parseObj(ext);
        } catch (Exception e) {
            reject(code, "扩展配置不是合法 JSON 对象");
            return;
        }
        Set<String> allowedKeys = code == AiEnum.ModelSceneCode.WHITE_BG ? EXT_KEYS_WHITE_BG : EXT_KEYS_SUIT;
        if (!allowedKeys.containsAll(json.keySet())) {
            reject(code, "扩展配置包含不支持的键 " + json.keySet());
        }
        if (code == AiEnum.ModelSceneCode.WHITE_BG) {
            checkCodes(code, "支持类目", json.getJSONArray("supportedCategories"), CATEGORY_CODES);
            return;
        }
        checkCodes(code, "支持质量档", json.getJSONArray("supportedTaskQualities"),
                AiModelSceneCapability.TASK_QUALITIES);
        JSONArray imageTypes = json.getJSONArray("imageTypes");
        if (imageTypes != null) {
            for (Object item : imageTypes) {
                if (!(item instanceof JSONObject type)) {
                    reject(code, "出图类型配置格式不合法");
                    return;
                }
                Integer typeCode = type.getInt("type");
                if (typeCode == null || !AiModelSceneCapability.DETAIL_IMAGE_TYPES.contains(typeCode)) {
                    reject(code, "出图类型仅支持 " + AiModelSceneCapability.DETAIL_IMAGE_TYPES);
                }
                checkOutputSizeMax(code, type.get("outputSizeMax"));
            }
        }
    }

    // 校验码值集合是否为允许集合子集
    private static void checkCodes(AiEnum.ModelSceneCode code, String label, JSONArray array, Set<Integer> allowed) {
        if (array == null) {
            return;
        }
        List<Integer> values = array.toList(Integer.class);
        if (!allowed.containsAll(values)) {
            reject(code, label + "仅支持 " + allowed);
        }
    }

    // 套图出图张数上限: 未配置跳过, 非数字或超出 1~上限拒绝
    private static void checkOutputSizeMax(AiEnum.ModelSceneCode code, Object value) {
        if (value == null) {
            return;
        }
        if (!(value instanceof Number number)) {
            reject(code, "出图张数上限须为 1~" + AiModelSceneCapability.DETAIL_IMAGE_OUTPUT_SIZE_MAX);
            return;
        }
        int outputSizeMax = number.intValue();
        if (outputSizeMax < 1 || outputSizeMax > AiModelSceneCapability.DETAIL_IMAGE_OUTPUT_SIZE_MAX) {
            reject(code, "出图张数上限须为 1~" + AiModelSceneCapability.DETAIL_IMAGE_OUTPUT_SIZE_MAX);
        }
    }

    // 统一越界异常
    private static void reject(AiEnum.ModelSceneCode code, String detail) {
        throw new PlatformException(BaseErrorCode.PARAM.getCode(), "场景配置越界: " + code.getValue() + " " + detail);
    }
}