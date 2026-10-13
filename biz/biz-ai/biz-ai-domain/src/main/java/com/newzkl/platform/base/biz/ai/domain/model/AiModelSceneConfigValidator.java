package com.newzkl.platform.base.biz.ai.domain.model;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.ai.model.image.AiImageClassify;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCapability;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneCode;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneSaveReq;
import com.newzkl.platform.base.biz.ai.model.model.AiModelType;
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
 * <p>保存/修改场景配置时按绘蛙接口能力逐项校验, 越界即拒; 仅对生图场景生效, 生视频沿用时长区间校验</p>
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
    private static final Set<Integer> CATEGORY_CODES = Arrays.stream(AiImageClassify.values())
            .map(AiImageClassify::getCode).collect(Collectors.toUnmodifiableSet());

    private AiModelSceneConfigValidator() {
    }

    /**
     * 校验场景配置是否落在绘蛙 API 允许范围内
     *
     * @param code  场景编码
     * @param scene 待保存的场景配置
     * @throws PlatformException 配置越界
     */
    public static void validate(AiModelSceneCode code, AiModelSceneSaveReq scene) {
        if (code.getModelType() != AiModelType.IMAGE) {
            // 生视频场景沿用既有视频时长区间校验, 不套用生图能力范围
            return;
        }
        checkUpperLimit(code, "商品图数量上限", scene.getInputImageCount(),
                AiModelSceneCapability.inputImageCountMax(code));
        checkLowerLimit(code, "商品图数量上限", scene.getInputImageCount(), 1);
        checkUpperLimit(code, "描述字符数上限", scene.getDescriptionLimit(),
                AiModelSceneCapability.textLimitMax(code));
        checkLowerLimit(code, "描述字符数上限", scene.getDescriptionLimit(), 1);
        checkUpperLimit(code, "出图数量上限", scene.getOutputCountLimit(),
                AiModelSceneCapability.outputCountMax(code));
        checkLowerLimit(code, "出图数量上限", scene.getOutputCountLimit(), 1);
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
        checkFormats(code, scene.getSupportedFormats());
        Set<String> allowedRatios = AiModelSceneCapability.ratios(code);
        checkOptions(code, "出图比例", scene.getRatios(), allowedRatios);
        Set<String> allowedResolutions = AiModelSceneCapability.resolutions(code);
        checkOptions(code, "出图分辨率", scene.getResolutions(), allowedResolutions);
        checkExt(code, scene.getExt());
    }

    // 数值上限: 为空跳过, 超上限拒绝
    private static void checkUpperLimit(AiModelSceneCode code, String label, Integer value, int max) {
        if (value != null && value > max) {
            reject(code, label + "不得超过 " + max);
        }
    }

    // 数值下限: 为空跳过, 低于 min 拒绝(领域侧兜底, 不单靠 Bean Validation)
    private static void checkLowerLimit(AiModelSceneCode code, String label, Integer value, int min) {
        if (value != null && value < min) {
            reject(code, label + "不得小于 " + min);
        }
    }

    // 格式: 非空时须为允许集合的子集
    private static void checkFormats(AiModelSceneCode code, Collection<String> formats) {
        if (formats == null || formats.isEmpty()) {
            return;
        }
        if (!AiModelSceneCapability.FORMATS.containsAll(formats)) {
            reject(code, "输入图格式仅支持 " + AiModelSceneCapability.FORMATS);
        }
    }

    // 选项集合: 不支持该场景时必须为空, 支持时须为允许集合的子集
    private static void checkOptions(AiModelSceneCode code, String label,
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
    private static void checkExt(AiModelSceneCode code, String ext) {
        if (StrUtil.isBlank(ext)) {
            return;
        }
        if (code == AiModelSceneCode.SCENE) {
            reject(code, "场景图不支持扩展配置");
        }
        JSONObject json;
        try {
            json = JSONUtil.parseObj(ext);
        } catch (Exception e) {
            reject(code, "扩展配置不是合法 JSON 对象");
            return;
        }
        Set<String> allowedKeys = code == AiModelSceneCode.WHITE_BG ? EXT_KEYS_WHITE_BG : EXT_KEYS_SUIT;
        if (!allowedKeys.containsAll(json.keySet())) {
            reject(code, "扩展配置包含不支持的键 " + json.keySet());
        }
        if (code == AiModelSceneCode.WHITE_BG) {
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
    private static void checkCodes(AiModelSceneCode code, String label, JSONArray array, Set<Integer> allowed) {
        if (array == null) {
            return;
        }
        List<Integer> values = array.toList(Integer.class);
        if (!allowed.containsAll(values)) {
            reject(code, label + "仅支持 " + allowed);
        }
    }

    // 套图出图张数上限: 未配置跳过, 非数字或超出 1~上限拒绝
    private static void checkOutputSizeMax(AiModelSceneCode code, Object value) {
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
    private static void reject(AiModelSceneCode code, String detail) {
        throw new PlatformException(BaseErrorCode.PARAM.getCode(), "场景配置越界: " + code.getValue() + " " + detail);
    }
}