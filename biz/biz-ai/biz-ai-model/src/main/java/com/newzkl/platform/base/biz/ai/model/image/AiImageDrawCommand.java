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
 * 出图比例统一承载前端意图, 供应商需要的宽高或画幅在通道内换算;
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
    private AiEnum.ModelSceneCode scene;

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
     * 出图比例
     * @ext 空表示未取到, 供应商通道按场景换算为宽高或画幅
     */
    private String ratio;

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
     * 白底图专属参数
     * @ext 白底图使用
     */
    private AiImageBackgroundSpec background;

    /**
     * 关联商品主键
     * @ext 选填; 仅随任务请求快照落库, 不参与生成逻辑
     */
    private Long spuId;
}
