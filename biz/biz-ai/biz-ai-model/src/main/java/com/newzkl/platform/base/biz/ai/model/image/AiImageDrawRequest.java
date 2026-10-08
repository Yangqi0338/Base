package com.newzkl.platform.base.biz.ai.model.image;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 生图绘制请求（域内统一入参，由各场景接口适配）
 *
 * <p>场景图、套图与换背景参数差异较大, 故对外拆分为多个接口; 进入领域后收敛为本统一结构,
 * 套图与换背景专属参数分别收进 {@link AiImageSuitSpec}、{@link AiImageBackgroundSpec},
 * 避免策略接口随场景参数漂移</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageDrawRequest {

    /**
     * 使用的模型 ID
     */
    private Long modelId;

    /**
     * 场景卡片
     */
    private AiImageScene scene;

    /**
     * 商品图地址列表
     */
    private List<String> imageUrls;

    /**
     * 商品名称
     * @ext 套图使用
     */
    private String itemTitle;

    /**
     * 商品描述/提示词
     * @ext 场景图与套图使用
     */
    private String itemDescription;

    /**
     * 出图张数
     * @ext 场景图与换背景使用
     */
    private Integer count;

    /**
     * 套图专属参数
     * @ext 套图使用
     */
    private AiImageSuitSpec suit;

    /**
     * 换背景专属参数
     * @ext 换背景使用
     */
    private AiImageBackgroundSpec background;

    /**
     * 生成图比例
     * @ext 换背景不支持, 输出跟随原图尺寸
     */
    private String ratio;

    /**
     * 生成图分辨率
     * @ext 换背景不支持, 输出跟随原图尺寸
     */
    private String resolution;

    /**
     * 幂等键
     */
    private String idempotentKey;
}