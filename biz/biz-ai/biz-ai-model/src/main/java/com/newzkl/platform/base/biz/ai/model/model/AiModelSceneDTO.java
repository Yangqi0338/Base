package com.newzkl.platform.base.biz.ai.model.model;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 模型场景配置内部数据
 */
@Data
@Builder
public class AiModelSceneDTO {

    /**
     * 场景配置 ID
     */
    private Long id;

    /**
     * 所属模型 ID
     */
    private Long modelId;

    /**
     * 场景编码
     * @ext 取 AiEnum.ModelSceneCode 枚举名
     */
    private String sceneCode;

    /**
     * 场景名称
     */
    private String sceneName;

    /**
     * 是否启用
     * @ext 1 启用, 0 停用
     */
    private Integer enabled;

    /**
     * 输入商品图数量上限
     * @ext 白底图恒为1; 场景图上限4; 商品套图上限5; 对应绘蛙 itemImages 上传数量
     */
    private Integer inputImageCount;

    /**
     * 单张输入图大小上限
     * @ext 单位 KB; 三场景统一单图 20KB~15360KB, 且分辨率大于 400*400, 此处仅存上限
     */
    private Integer inputImageSizeMaxKb;

    /**
     * 单张输入图大小下限
     * @ext 单位 KB; 三场景统一不小于 20KB
     */
    private Integer inputImageSizeMinKb;

    /**
     * 输入图宽度下限
     * @ext 单位像素
     */
    private Integer inputImageWidthMin;

    /**
     * 输入图高度下限
     * @ext 单位像素
     */
    private Integer inputImageHeightMin;

    /**
     * 支持的输入图格式
     * @ext 三场景统一 jpg/jpeg/png; 创建任务时校验实际格式
     */
    private List<String> supportedFormats;

    /**
     * 文本内容字符数上限
     * @ext 白底图=背景提示词 scenes[].prompt 上限500; 场景图=itemDescription 上限1000; 商品套图=productFeatures 上限2500
     */
    private Integer descriptionLimit;

    /**
     * 支持的出图比例
     * @ext 场景图与商品套图支持 1:1/3:4/4:3/9:16/16:9; 白底图不支持, 输出跟随原图; 列表首项即默认比例
     */
    private List<String> ratios;

    /**
     * 支持的出图分辨率
     * @ext 场景图支持 4K/2K/1K; 白底图与商品套图不支持; 列表首项即默认分辨率
     */
    private List<String> resolutions;

    /**
     * 单次出图数量上限
     * @ext 场景图上限4; 白底图上限8; 商品套图对应 detailPageImageTypeConfigs[].outputSize 上限8
     */
    private Integer outputCountLimit;

    /**
     * 最短时长
     * @ext 单位秒, 生视频场景使用
     */
    private Integer minDuration;

    /**
     * 最长时长
     * @ext 单位秒, 生视频场景使用
     */
    private Integer maxDuration;

    /**
     * 场景专有扩展配置
     * @ext JSON 对象字符串; 白底图 {"supportedCategories":[2000,3000]} 取 AiEnum.ImageClassify 枚举编码, 空表示不限; 商品套图 {"supportedTaskQualities":[2,1],"imageTypes":[{"type":5,"outputSizeMax":8}]} 质量档列表首项即默认; 场景图留空
     */
    private String ext;
}