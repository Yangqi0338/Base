package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
import java.util.List;

/**
 * 视频实际提交参数
 */
@Data
public class AiVideoSubmitCommand {
    /**
     * 模型标识
     */
    private Long modelId;
    /**
     * 商品图片
     */
    private List<String> imageUrls;
    /**
     * 最终商品描述
     */
    private String itemDescription;
    /**
     * 视频比例
     */
    private String ratio;
    /**
     * 分辨率
     */
    private String resolution;
    /**
     * 生成秒数
     */
    private Integer duration;
    /**
     * 口播开关
     */
    private Boolean enableVoiceover;
    /**
     * 字幕开关
     */
    private Boolean enableSubtitle;
}
