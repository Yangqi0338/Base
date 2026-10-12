package com.newzkl.platform.base.biz.ai.model.image;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 图片元信息
 *
 * <p>供生图发起前校验输入图大小、格式与分辨率, 取不到时整体为空</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageMeta {

    /**
     * 图片字节大小
     * @ext 空表示未取到
     */
    private Long sizeBytes;

    /**
     * 图片格式
     * @ext 小写扩展名, 如 jpg/png; 空表示未取到
     */
    private String format;

    /**
     * 图片宽度
     * @ext 单位像素, 空表示未取到
     */
    private Integer width;

    /**
     * 图片高度
     * @ext 单位像素, 空表示未取到
     */
    private Integer height;
}