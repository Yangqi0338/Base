package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
import java.util.List;

/**
 * 视频生成请求
 */
@Data
public class AiVideoGenerateReq {
    /**
     * 模型标识
     */
    @jakarta.validation.constraints.NotNull
    private Long modelId;
    /**
     * 请求幂等标识
     */
    @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 64)
    private String idempotentKey;
    /**
     * 商品图片列表
     */
    @jakarta.validation.constraints.NotEmpty @jakarta.validation.constraints.Size(max = 4)
    private List<@jakarta.validation.constraints.NotBlank String> imageUrls;
    /**
     * 商品描述
     */
    @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 3000)
    private String itemDescription;
    /**
     * 视频比例
     */
    private String ratio;
    /**
     * 视频分辨率
     */
    private String resolution;
    /**
     * 请求生成秒数
     */
    @jakarta.validation.constraints.Min(10)
    @jakarta.validation.constraints.Max(15)
    private Integer duration;
    /**
     * 是否开启口播
     */
    private Boolean enableVoiceover;
    /**
     * 是否开启字幕
     */
    private Boolean enableSubtitle;
}
