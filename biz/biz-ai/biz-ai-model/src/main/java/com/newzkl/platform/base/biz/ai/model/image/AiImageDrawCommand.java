package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 生图绘制指令
 *
 * <p>领域按场景装配出的供应商无关指令, 由供应商通道翻译为具体协议;
 * 套图张数 len 决定按张计费的合计</p>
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
    private AiEnum.ImageScene scene;

    /**
     * 商品图地址列表
     */
    private List<String> imageUrls;

    /**
     * 用户意图
     * @ext 场景图=卖点/文案/风格/场景; 详情页套图=内容要求描述
     */
    private String userPrompt;

    /**
     * 套图张数
     * @ext 场景图=len 快照, 计费张数按该值计; 主图/详情页套图固定 5 张
     */
    private Integer len;

    /**
     * 出图宽度
     * @ext 单位像素; 白底图与场景图使用
     */
    private Integer width;

    /**
     * 出图高度
     * @ext 单位像素; 白底图与场景图使用
     */
    private Integer height;

    /**
     * 出图画幅
     * @ext 主图套图使用, 仅 1:1/3:4
     */
    private String formatMode;

    /**
     * 人群策略开关
     * @ext 场景图使用; 空表示未传, 由域内取场景配置默认
     */
    private Boolean people;

    /**
     * 补充生成要求
     * @ext 主图套图使用, 商品名/类目/品牌名/商品描述等
     */
    private String userInput;

    /**
     * 换背景专属参数
     * @ext 白底图使用
     */
    private AiImageBackgroundSpec background;
}
