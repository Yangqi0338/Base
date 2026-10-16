package com.newzkl.platform.base.biz.ai.model.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import java.util.Map;
import java.util.Set;

/**
 * 各模型场景的 API 允许范围
 *
 * <p>平台保存场景配置时据此校验, 防止配置越出供应商接口能力;
 * 生图常量口径取电商策略图像生成 API 文档, 生视频沿用绘蛙视频 API 文档</p>
 */
public final class AiModelSceneCapability {

    /**
     * 生图允许的输入图格式
     * @ext 四生图场景统一 jpg/jpeg/png/bmp/webp, 不支持透明道
     */
    public static final Set<String> FORMATS_IMAGE = Set.of("jpg", "jpeg", "png", "bmp", "webp");

    /**
     * 生视频允许的输入图格式
     * @ext 绘蛙视频接口沿用 jpg/jpeg/png
     */
    public static final Set<String> FORMATS_VIDEO = Set.of("jpg", "jpeg", "png");

    /**
     * 生图单张输入图大小上限
     * @ext 单位 KB, 电商策略图像生成接口 20480(20MB)
     */
    public static final int IMAGE_SIZE_KB_MAX = 20 * 1024;

    /**
     * 生视频单张输入图大小上限
     * @ext 单位 KB, 绘蛙视频接口 15360(15MB)
     */
    public static final int VIDEO_IMAGE_SIZE_KB_MAX = 15 * 1024;

    /**
     * 生图输入图单边像素下限
     * @ext 单位像素, 电商策略图像生成接口输入图宽高下限 240
     */
    public static final int IMAGE_PIXEL_MIN = 240;

    /**
     * 生图输入图单边像素上限
     * @ext 单位像素, 电商策略图像生成接口输入图宽高上限 8000
     */
    public static final int IMAGE_PIXEL_MAX = 8000;

    /**
     * 生视频输入图单边像素下限
     * @ext 单位像素, 绘蛙视频接口要求输入图大于 400
     */
    public static final int VIDEO_IMAGE_PIXEL_MIN = 401;

    /**
     * 生图出图单边像素上限
     * @ext 单位像素, 白底图与场景图输出宽高均不超过 2048
     */
    public static final int OUTPUT_SIZE_MAX = 2048;

    /**
     * 场景图出图总像素下限
     * @ext 营销广告套图总像素须不小于 768*768
     */
    public static final int SCENE_OUTPUT_PIXEL_MIN = 768 * 768;

    /**
     * 生图出图总像素上限
     * @ext 营销广告套图总像素须不超过 2048*2048
     */
    public static final int OUTPUT_PIXEL_MAX = 2048 * 2048;

    /**
     * 主图套图固定产出张数
     * @ext 供应商固定一次产出 5 张主图
     */
    public static final int MAIN_IMAGE_SET_OUTPUT_COUNT = 5;

    /**
     * 详情页套图固定产出张数
     * @ext 供应商固定一次产出 5 屏商详分图, 拼合长图不计
     */
    public static final int DETAIL_PAGE_SET_OUTPUT_COUNT = 5;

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
     * 各场景允许的出图画幅
     * @ext 主图套图支持 1:1/3:4, 生视频支持 16:9/9:16/1:1; 缺该场景表示不支持画幅
     */
    private static final Map<AiEnum.ModelSceneCode, Set<String>> RATIOS = Map.of(
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, Set.of("1:1", "3:4"),
            AiEnum.ModelSceneCode.VIDEO_GENERATE, Set.of("16:9", "9:16", "1:1"));

    /**
     * 各场景允许的出图分辨率
     * @ext 生视频支持 720/1080; 缺该场景表示不支持分辨率
     */
    private static final Map<AiEnum.ModelSceneCode, Set<String>> RESOLUTIONS = Map.of(
            AiEnum.ModelSceneCode.VIDEO_GENERATE, Set.of("720", "1080"));

    /**
     * 各场景输入商品图数量上限
     * @ext 白底图/场景图/详情页套图为单图, 主图套图 1~5 张, 生视频沿用绘蛙 4 张
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> INPUT_IMAGE_COUNT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 1,
            AiEnum.ModelSceneCode.SCENE, 1,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 5,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 1,
            AiEnum.ModelSceneCode.VIDEO_GENERATE, 4);

    /**
     * 各场景文本内容字符数上限
     * @ext 白底图=广告文案 500; 场景图=用户意图 1000; 主图套图=补充要求 1000; 详情页套图=内容要求 2500; 生视频沿用 3000
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> TEXT_LIMIT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 500,
            AiEnum.ModelSceneCode.SCENE, 1000,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 1000,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 2500,
            AiEnum.ModelSceneCode.VIDEO_GENERATE, 3000);

    /**
     * 各场景单次出图数量上限
     * @ext 白底图恒 1 张, 场景图 1~5 张, 主图/详情页套图恒 5 张; 生视频单次产出一条视频不适用
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> OUTPUT_COUNT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 1,
            AiEnum.ModelSceneCode.SCENE, 5,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 5,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 5);

    private AiModelSceneCapability() {
    }

    /**
     * 取场景允许的出图画幅
     *
     * @param code 场景编码
     * @return 允许集合, 空集合表示该场景不支持画幅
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
