package com.newzkl.platform.base.biz.ai.model.video;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 视频生成请求
 *
 * <p>图生广告片单入口, 分辨率决定走 720P 或 1080P 生成接口</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiVideoGenerateReq {

    /**
     * 模型标识
     */
    @NotNull
    private Long modelId;

    /**
     * 请求幂等标识
     */
    @NotBlank
    @Size(max = 64)
    private String idempotentKey;

    /**
     * 首帧广告图地址
     * @ext 单张, 尺寸不超过 2048*2048
     */
    @NotBlank
    private String imageUrl;

    /**
     * 干预提示词
     * @ext 选填, 为空由供应商发挥
     */
    @Size(max = 3000)
    private String prompt;

    /**
     * 视频比例
     * @ext 16:9/4:3/1:1/3:4/9:16
     */
    @NotBlank
    private String ratio;

    /**
     * 视频分辨率
     * @ext 720 或 1080, 决定调用的生成接口
     */
    @NotBlank
    private String resolution;

    /**
     * 关联商品主键
     * @ext 选填; 仅随任务请求快照保留并回显, 不触发素材转存
     */
    private Long spuId;

    /**
     * 模板类目（使用场景）
     * @ext 前端选择模板类目后传入，AI创建时保存在任务中，前端经 /material/upload 转素材时携带
     */
    private AiEnum.PromptCategory category;
}
