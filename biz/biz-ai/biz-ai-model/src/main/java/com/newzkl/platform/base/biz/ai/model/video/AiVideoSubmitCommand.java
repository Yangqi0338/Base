package com.newzkl.platform.base.biz.ai.model.video;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视频实际提交参数
 *
 * <p>已补齐默认值的供应商提交快照, 分辨率决定走 720P 或 1080P 生成接口</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiVideoSubmitCommand {

    /**
     * 首帧广告图地址
     */
    private String imageUrl;

    /**
     * 干预提示词
     */
    private String prompt;

    /**
     * 解说语言
     */
    private String language;

    /**
     * 面向地域
     */
    private String area;

    /**
     * 视频比例
     */
    private String ratio;

    /**
     * 视频分辨率
     */
    private String resolution;
}
