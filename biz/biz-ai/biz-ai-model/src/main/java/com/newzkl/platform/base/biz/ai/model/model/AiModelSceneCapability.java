package com.newzkl.platform.base.biz.ai.model.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import java.util.Map;
import java.util.Set;

/**
 * 各模型场景的 API 允许范围
 *
 * <p>平台保存场景配置时据此校验, 防止配置越出供应商接口能力;
 * 生图常量口径取电商策略图像生成 API 文档, 生视频取电商展示视频 API 文档</p>
 */
public final class AiModelSceneCapability {

    /**
     * 生图允许的输入图格式
     * @ext 四生图场景统一 jpg/jpeg/png/bmp/webp, 不支持透明道
     */
    public static final Set<String> FORMATS_IMAGE = Set.of("jpg", "jpeg", "png", "bmp", "webp");

    /**
     * 生视频允许的输入图格式
     * @ext 电商展示视频接口沿用 jpg/jpeg/png
     */
    public static final Set<String> FORMATS_VIDEO = Set.of("jpg", "jpeg", "png");

    /**
     * 生图单张输入图大小上限
     * @ext 单位 KB, 电商策略图像生成接口 20480(20MB)
     */
    public static final int IMAGE_SIZE_KB_MAX = 20 * 1024;

    /**
     * 生视频单张输入图大小上限
     * @ext 单位 KB, 电商展示视频接口首帧图尺寸不超过 2048*2048, 平台侧沿用 15360(15MB) 作字节兜底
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
     * 生图输入图与出图的长短边比上限
     * @ext 供应商要求宽高比落在 1:8~8:1, 两侧对称, 等价于长边与短边之比不超过 8
     */
    public static final int IMAGE_RATIO_MAX = 8;

    /**
     * 生视频输入图单边像素下限
     * @ext 单位像素, 电商展示视频接口未明确下限, 沿用 401 口径
     */
    public static final int VIDEO_IMAGE_PIXEL_MIN = 401;

    /**
     * 生图出图单边像素下限
     * @ext 单位像素, 所有生图场景输出宽高均不小于 768
     */
    public static final int OUTPUT_SIZE_MIN = 768;

    /**
     * 生图出图单边像素上限
     * @ext 单位像素, 所有生图场景输出宽高均不超过 2048
     */
    public static final int OUTPUT_SIZE_MAX = 2048;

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
     * 生视频解说语言
     * @ext 客户端不传, 服务端统一取该值; 电商展示视频接口支持 中文/英文/韩文/日文/泰文
     */
    public static final String LANGUAGE_DEFAULT = "中文";

    /**
     * 生视频面向地域
     * @ext 客户端不传, 服务端统一取该值; 电商展示视频接口支持 中国/欧美/韩国/日本/泰国
     */
    public static final String AREA_DEFAULT = "中国";

    /**
     * 各场景允许的出图比例
     * @ext 白底图与场景图支持五种常规比例, 主图套图只支持 1:1/3:4, 生视频支持 16:9/4:3/1:1/3:4/9:16; 详情页套图接口不接收比例故不配置
     */
    private static final Map<AiEnum.ModelSceneCode, Set<String>> RATIOS = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, Set.of("1:1", "3:4", "4:3", "9:16", "16:9"),
            AiEnum.ModelSceneCode.SCENE, Set.of("1:1", "3:4", "4:3", "9:16", "16:9"),
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, Set.of("1:1", "3:4"),
            AiEnum.ModelSceneCode.IMAGE_DESIGN, Set.of("1:1"),
            AiEnum.ModelSceneCode.VIDEO_GENERATE, Set.of("16:9", "4:3", "1:1", "3:4", "9:16"));

    /**
     * 白底图与场景图的比例到输出像素
     * @ext 值按 [宽, 高] 排列; 供应商这两个接口只认宽高, 提交前由本映射换算
     */
    private static final Map<String, int[]> PHOTO_RATIO_PIXELS = Map.of(
            "1:1", new int[]{1000, 1000},
            "3:4", new int[]{1500, 2000},
            "4:3", new int[]{2000, 1500},
            "9:16", new int[]{900, 1600},
            "16:9", new int[]{1600, 900});

    /**
     * 图片设计的比例到输出像素
     * @ext 千问图片接口按宽高传参, 本期仅开放 1:1
     */
    private static final Map<String, int[]> DESIGN_RATIO_PIXELS = Map.of(
            "1:1", new int[]{1024, 1024});

    /**
     * 主图套图的比例到输出像素
     * @ext 值按 [宽, 高] 排列, 与供应商 format_mode 对应的固定画幅一致; 套图直接传比例, 该映射用于校验
     */
    private static final Map<String, int[]> SUIT_RATIO_PIXELS = Map.of(
            "1:1", new int[]{1440, 1440},
            "3:4", new int[]{1440, 1920});

    /**
     * 各场景允许的出图分辨率
     * @ext 生视频支持 720/1080; 缺该场景表示不支持分辨率
     */
    private static final Map<AiEnum.ModelSceneCode, Set<String>> RESOLUTIONS = Map.of(
            AiEnum.ModelSceneCode.VIDEO_GENERATE, Set.of("720", "1080"));

    /**
     * 各场景输入商品图数量上限
     * @ext 白底图/场景图/详情页套图/生视频为单图, 主图套图 1~5 张
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> INPUT_IMAGE_COUNT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 1,
            AiEnum.ModelSceneCode.SCENE, 1,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 5,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 1,
            AiEnum.ModelSceneCode.IMAGE_DESIGN, 1,
            AiEnum.ModelSceneCode.VIDEO_GENERATE, 1);

    /**
     * 各场景文本内容字符数上限
     * @ext 白底图=广告文案 500; 场景图=用户意图 1000; 主图套图=补充要求 1000; 详情页套图=内容要求 2500; 生视频=干预提示词上限 3000
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> TEXT_LIMIT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 500,
            AiEnum.ModelSceneCode.SCENE, 1000,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 1000,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 2500,
            AiEnum.ModelSceneCode.IMAGE_DESIGN, 1000,
            AiEnum.ModelSceneCode.VIDEO_GENERATE, 3000);

    /**
     * 各场景单次出图数量上限
     * @ext 白底图恒 1 张, 场景图 1~5 张, 主图/详情页套图恒 5 张; 生视频单次产出一条视频不适用
     */
    private static final Map<AiEnum.ModelSceneCode, Integer> OUTPUT_COUNT_MAX = Map.of(
            AiEnum.ModelSceneCode.WHITE_BG, 1,
            AiEnum.ModelSceneCode.SCENE, 5,
            AiEnum.ModelSceneCode.MAIN_IMAGE_SET, 5,
            AiEnum.ModelSceneCode.DETAIL_PAGE_SET, 5,
            AiEnum.ModelSceneCode.IMAGE_DESIGN, 1);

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

    /**
     * 按场景与出图比例取输出像素
     *
     * @param scene 场景卡片
     * @param ratio 出图比例
     * @return 宽高数组 [宽, 高], 比例为空或在场景不支持时返回 null
     */
    public static int[] ratioPixels(AiEnum.ModelSceneCode scene, String ratio) {
        if (ratio == null || ratio.isBlank()) {
            return null;
        }
        return switch (scene) {
            case WHITE_BG, SCENE -> PHOTO_RATIO_PIXELS.get(ratio);
            case MAIN_IMAGE_SET -> SUIT_RATIO_PIXELS.get(ratio);
            case IMAGE_DESIGN -> DESIGN_RATIO_PIXELS.get(ratio);
            case DETAIL_PAGE_SET, VIDEO_GENERATE -> null;
        };
    }
}
