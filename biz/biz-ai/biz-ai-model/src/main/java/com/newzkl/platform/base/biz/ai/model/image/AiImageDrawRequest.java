package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 生图绘制请求（域内统一入参，由各场景接口适配）
 *
 * <p>四场景参数差异较大, 故对外拆分为多个接口; 进入领域后收敛为本统一结构,
 * 场景差异靠画幅、宽高、张数与人群开关等通用字段承载, 换背景专属参数收进
 * {@link AiImageBackgroundSpec}, 避免策略接口随场景参数漂移</p>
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

    /**
     * 幂等键
     */
    private String idempotentKey;
}
