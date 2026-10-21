package com.newzkl.platform.base.biz.ai.model.video;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * 视频水印处理进度
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiVideoWatermarkProgressDTO {
    /**
     * 水印视频是否已完成
     */
    private boolean complete;

    /**
     * 水印处理是否失败
     */
    private boolean failed;

    /**
     * 已完成的水印视频文件
     */
    private AiVideoStoredFileDTO file;
}
