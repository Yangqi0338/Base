package com.newzkl.platform.base.biz.ai.model.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 模型场景配置请求
 *
 * <p>随模型整体保存, 按场景编码区分生图与生视频能力参数; 保存前按供应商 API 允许范围校验, 超范围拒绝</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AiModelSceneSaveReq {

    /**
     * 场景编码
     * @ext 取 AiEnum.ModelSceneCode 枚举名
     */
    @NotBlank
    private String sceneCode;

    /**
     * 场景名称
     */
    @NotBlank
    private String sceneName;

    /**
     * 是否启用
     * @ext 传 false 停用, 停用后不参与生成
     */
    @NotNull
    private Boolean enabled;

    /**
     * 输入商品图数量上限
     * @ext 白底图/场景图/详情页套图/生视频恒为1; 商品主图套图上限5
     */
    @Min(1)
    private Integer inputImageCount;

    /**
     * 单张输入图大小上限
     * @ext 单位 KB; 生图四场景统一 20480KB(20MB); 生视频沿用 15360KB
     */
    @Min(1)
    @Max(20480)
    private Integer inputImageSizeMaxKb;

    /**
     * 输入图宽度下限
     * @ext 单位像素; 生图四场景统一 240; 生视频沿用大于 400 口径
     */
    @Min(240)
    private Integer inputImageWidthMin;

    /**
     * 输入图宽度上限
     * @ext 单位像素; 供应商硬上限 8000, 配置值不得超过该上限
     */
    @Min(1)
    @Max(8000)
    private Integer inputImageWidthMax;

    /**
     * 输入图高度下限
     * @ext 单位像素; 生图四场景统一 240; 生视频沿用大于 400 口径
     */
    @Min(240)
    private Integer inputImageHeightMin;

    /**
     * 输入图高度上限
     * @ext 单位像素; 供应商硬上限 8000, 配置值不得超过该上限
     */
    @Min(1)
    @Max(8000)
    private Integer inputImageHeightMax;

    /**
     * 输入图长短边比上限
     * @ext 供应商要求输入图宽高比落在 1:8~8:1, 两侧对称, 等价于长边与短边之比不超过该值, 硬上限 8
     */
    @Min(1)
    @Max(8)
    private Integer inputImageRatioMax;

    /**
     * 支持的输入图格式
     * @ext 生图四场景 jpg/jpeg/png/bmp/webp(供应商不支持透明道); 生视频 jpg/jpeg/png; 创建任务时校验实际格式
     */
    private List<String> supportedFormats;

    /**
     * 文本内容字符数上限
     * @ext 白底图=广告文案 prompt 上限500; 场景图=user_prompt 上限1000; 主图套图=user_input 上限1000; 详情页套图=商详长图 prompt 上限2500; 生视频=干预提示词上限3000
     */
    @Min(1)
    private Integer descriptionLimit;

    /**
     * 场景提示
     * @ext 纯文本, 平台按场景维护的提示词内容, 可空
     */
    private String scenePrompt;

    /**
     * 支持的出图画幅
     * @ext 白底图与场景图存 ["1:1","3:4","4:3","9:16","16:9"], 主图套图存 ["1:1","3:4"], 首项即默认比例; 详情页套图接口不接收比例存 null; 生视频 16:9/4:3/1:1/3:4/9:16
     */
    private List<String> ratios;

    /**
     * 支持的出图分辨率
     * @ext 仅生视频使用 720/1080; 生图四场景改用宽高/像素约束, 须为空
     */
    private List<String> resolutions;

    /**
     * 单次出图数量上限
     * @ext 白底图恒为1; 场景图=len 上限5; 主图套图/详情页套图恒为5(固定产出五张); 生视频不适用须为空
     */
    @Min(1)
    private Integer outputCountLimit;

    /**
     * 出图数量下限
     * @ext 白底图恒 1 张不适用; 场景图=用户可选张数下限; 主图套图/详情页套图固定 5 张时上下限同填 5; 生视频不适用须为空
     */
    @Min(1)
    private Integer outputCountMin;

    /**
     * 输出图宽度下限
     * @ext 单位像素; 所有生图场景统一适用, 下限 768; 生视频不适用须为空
     */
    @Min(768)
    @Max(2048)
    private Integer outputWidthMin;

    /**
     * 输出图宽度上限
     * @ext 单位像素; 所有生图场景统一适用, 上限 2048; 生视频不适用须为空
     */
    @Min(768)
    @Max(2048)
    private Integer outputWidthMax;

    /**
     * 输出图高度下限
     * @ext 单位像素; 所有生图场景统一适用, 下限 768; 生视频不适用须为空
     */
    @Min(768)
    @Max(2048)
    private Integer outputHeightMin;

    /**
     * 输出图高度上限
     * @ext 单位像素; 所有生图场景统一适用, 上限 2048; 生视频不适用须为空
     */
    @Min(768)
    @Max(2048)
    private Integer outputHeightMax;

    /**
     * 出图长短边比上限
     * @ext 供应商要求出图宽高比落在 1:8~8:1, 两侧对称, 等价于长边与短边之比不超过该值, 硬上限 8; 生视频不适用须为空
     */
    @Min(1)
    @Max(8)
    private Integer outputRatioMax;

    /**
     * 场景专有扩展配置
     * @ext JSON 对象字符串; 场景图 {"peopleEnabled":true} 是否启用人群策略指导生成; 白底图/主图套图/详情页套图留空对象; 生视频留空
     */
    private String ext;
}