package com.newzkl.platform.base.biz.ai.model.image;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 生成商品套图请求
 *
 * <p>一次任务自动拆出主图 + 详情图 + 卖点图, A+ 图按张指定;
 * 按张计费: 普通图一档单张售价, A+ 图另一档</p>
 */
public record AiImageSuitGenerateReq(
        /**
         * 使用的模型 ID
         */
        @NotNull Long modelId,
        /**
         * 商品图 URL 列表
         * @ext 同一商品, 1-5 张, 图生图保真底图
         */
        @NotNull @Size(min = 1, max = 5) List<@NotBlank @Size(max = 1024) String> imageUrls,
        /**
         * 商品名称
         * @ext 卖点图文案来源, 可空, 上限 1000 字符
         */
        @Size(max = 1000) String itemTitle,
        /**
         * 商品描述
         * @ext 空则取运营配置的提示词模板; 上限 2500 字符
         */
        @Size(max = 2500) String itemDescription,
        /**
         * 场景图(主图)张数
         * @ext 空取系统默认值, 0-12
         */
        @Min(0) @Max(12) Integer sceneImgCount,
        /**
         * 卖点图张数
         * @ext 空取系统默认值, 0-12
         */
        @Min(0) @Max(12) Integer sellPointImgCount,
        /**
         * 非白底细节图张数
         * @ext 空取系统默认值, 0-12
         */
        @Min(0) @Max(12) Integer detailImgNonWhiteBgCount,
        /**
         * 白底细节图张数
         * @ext 空取系统默认值, 0-12
         */
        @Min(0) @Max(12) Integer detailImgWhiteBgCount,
        /**
         * 普通 A+ 图张数
         * @ext 空视为 0 不生成, 0-12
         */
        @Min(0) @Max(12) Integer aplusNum,
        /**
         * 高级 A+ 图(电脑端)张数
         * @ext 空视为 0 不生成, 0-12
         */
        @Min(0) @Max(12) Integer aplusProNum,
        /**
         * 是否生成高级 A+ 图手机端
         * @ext 张数与高级 A+ 电脑端一致, 空视为 false
         */
        Boolean aplusProGenMobile,
        /**
         * 卖点图参考图 URL 列表
         * @ext 仅供卖点图使用, 数量需与卖点图张数一致
         */
        @Size(max = 12) List<@NotBlank @Size(max = 1024) String> sceneRefImageUrls,
        /**
         * A+ 图参考图 URL 列表
         * @ext 仅供 A+ 图使用
         */
        @Size(max = 12) List<@NotBlank @Size(max = 1024) String> aplusRefImageUrls,
        /**
         * 卖点文案输出语言
         * @ext 仅对卖点图与 A+ 图生效, 空取默认英语
         */
        AiImageOutputLanguage outputLanguage,
        /**
         * 生成图比例
         * @ext 空取默认值 1:1, 对 A+ 图不生效
         */
        @Pattern(regexp = "1:1|3:4|4:3|9:16|16:9") String ratio,
        /**
         * 生成图分辨率
         * @ext 空取默认值 2K, 对 A+ 图不生效
         */
        @Pattern(regexp = "1K|2K|4K") String resolution,
        /**
         * 幂等键
         * @ext 前端一次点击一个键, 防重复建任务重复扣减
         */
        @NotBlank @Size(max = 64) String idempotentKey) {
}
