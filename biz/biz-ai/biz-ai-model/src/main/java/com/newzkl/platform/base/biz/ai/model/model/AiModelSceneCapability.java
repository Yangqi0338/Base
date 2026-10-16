package com.newzkl.platform.base.biz.ai.model.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import java.util.Map;
import java.util.Set;

/**
 * 绘蛙各模型场景的 API 允许范围
 *
 * <p>平台保存场景配置时据此校验, 防止配置越出供应商接口能力; 生图常量口径取绘蛙图片 API 文档, 生视频取绘蛙视频 API 文档</p>
 */
public final class AiModelSceneCapability {

    /**
     * 允许的输入图格式
     * @ext 生图三场景与生视频统一 jpg/jpeg/png
     */
    public static final Set<String> FORMATS = Set.of("jpg", "jpeg", "png");

    /**
     * 单张输入图大小上限
     * @ext 单位 KB, 生图三场景与生视频统一 15360
     */
    public static final int IMAGE_SIZE_KB_MAX = 15 * 1024;

    /**
     * 单张输入图大小下限
     * @ext 单位 KB, 生图三场景与生视频统一 20
     */
    public static final int IMAGE_SIZE_KB_MIN = 20;

    /**
     * 输入图宽高下限配置的最小值
     * @ext 单位像素, 生图三场景与生视频统一须大于 400, 故配置下界取 401
     */
    public static final int IMAGE_PIXEL_MIN = 401;

    /**
     * 生视频请求时长下限
     * @ext 单位秒, 绘蛙视频接口 duration 可选 10~15
     */
    public static final int VIDEO_DURATION_MIN = 10;

    /**
     * 生视频请求时长上限
     * @ext 单位秒, 绘蛙视频接口 duration 可选 10~15
     */
    public static final int VIDEO_DURATION_MAX = 15;

    /**
     * 商详套图单个出图类型的出图张数上限
     * @ext 对应商品套图 ext.imageTypes[].outputSizeMax
     */
    public static final int DETAIL_IMAGE_OUTPUT_SIZE_MAX = 8;

    /**
     * 允许的生图质量档
     * @ext 1 均衡, 2 效果更优; 商品套图使用
     */
    public static final Set<Integer> TASK_QUALITIES = Set.of(1, 2);

    /**
     * 允许的商详套图出图类型
     * @ext 1 商品首图, 2 模特上身图, 3 服装平铺图, 4 服装细节图, 5 商详套图, 6 卖点详解图
     */
    public static final Set<Integer> DETAIL_IMAGE_TYPES = Set.of(1, 2, 3, 4, 5, 6);

    /**
     * 各场景允许的出图比例
     * @ext 生图场景图与商品套图支持 1:1/3:4/4:3/9:16/16:9, 生视频支持 16:9/9:16/1:1; 缺该场景表示不支持比例
     */
    private static final Map<AiEnum.ModelSceneCode, Set<String>> RATIOS = Map.of(
            AiEnum.ModelSceneCode.SCENE, Set.of("1:1", "3:4", "4:3", "9:16", "16:9"),
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, Set.of("1:1", "3:4", "4:3", "9:16", "16:9"),
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, Set.of("1:1", "3:4", "4:3", "9:16", "16:9"),
            AiEnum.ModelSceneCode.VIDEO_GENERATE, Set.of("16:9", "9:16", "1:1"));

    /**
     * 各场景允许的出图分辨率
     * @ext 生图仅场景图支持 4K/2K/1K, 生视频支持 720/1080; 缺该场景表示不支持分辨率
     */
    private static final Map<AiEnum.ModelSceneCode, Set<String>> RESOLUTIONS = Map.of(
            AiEnum.ModelSceneCode.SCENE, Set.of("4K", "2K", "1K"),
            AiEnum.ModelSceneCode.VIDEO_GENERATE, Set.of("720", "1080"));

    /**
     * 各场景输入商品图数量上限
     * @ext 生视频对应绘蛙 itemImages 上传数量上限 4
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> INPUT_IMAGE_COUNT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 1,
            AiEnum.ModelSceneCode.SCENE, 4,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 5,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 5,
            AiEnum.ModelSceneCode.VIDEO_GENERATE, 4);

    /**
     * 各场景文本内容字符数上限
     * @ext 白底图=背景提示词 500; 场景图=商品描述 1000; 商品套图=商品信息 2500; 生视频=商品描述 3000
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> TEXT_LIMIT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 500,
            AiEnum.ModelSceneCode.SCENE, 1000,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 2500,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 2500,
            AiEnum.ModelSceneCode.VIDEO_GENERATE, 3000);

    /**
     * 各场景单次出图数量上限
     * @ext 生视频单次产出一条视频, 不适用该上限
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> OUTPUT_COUNT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 8,
            AiEnum.ModelSceneCode.SCENE, 4,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 8,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 8);

    private AiModelSceneCapability() {
    }

    /**
     * 取场景允许的出图比例
     *
     * @param code 场景编码
     * @return 允许集合, 空集合表示该场景不支持比例
     */
    public static Set<String> ratios(AiEnum.ModelSceneCode code) {
        return RATIOS.getOrDefault(code, Set.of());
    }

    /**
     * 取场景允许的出图分辨率
     *
     * @param code 场景编码
     * @return 允许集合, 空集合表示该场景不支持分辨率
     */
    public static Set<String> resolutions(AiEnum.ModelSceneCode code) {
        return RESOLUTIONS.getOrDefault(code, Set.of());
    }

    /**
     * 取场景输入商品图数量上限
     *
     * @param code 场景编码
     * @return 数量上限, 无配置返回 0
     */
    public static int inputImageCountMax(AiEnum.ModelSceneCode code) {
        return INPUT_IMAGE_COUNT_MAX.getOrDefault(code, 0);
    }

    /**
     * 取场景文本内容字符数上限
     *
     * @param code 场景编码
     * @return 字符数上限, 无配置返回 0
     */
    public static int textLimitMax(AiEnum.ModelSceneCode code) {
        return TEXT_LIMIT_MAX.getOrDefault(code, 0);
    }

    /**
     * 取场景单次出图数量上限
     *
     * @param code 场景编码
     * @return 数量上限, 无配置返回 0
     */
    public static int outputCountMax(AiEnum.ModelSceneCode code) {
        return OUTPUT_COUNT_MAX.getOrDefault(code, 0);
    }
}