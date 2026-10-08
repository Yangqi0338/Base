package com.newzkl.platform.base.biz.ai.model.image;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 生图绘制指令
 *
 * <p>领域按场景装配出的供应商无关指令, 由供应商通道翻译为具体协议;
 * 各类型张数决定按张计费的合计</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageDrawCommand {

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
}