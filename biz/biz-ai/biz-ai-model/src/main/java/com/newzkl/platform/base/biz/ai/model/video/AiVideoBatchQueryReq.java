package com.newzkl.platform.base.biz.ai.model.video;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 视频批次查询请求
 */
@Data
public class AiVideoBatchQueryReq {

    /**
     * 批次号
     */
    @NotBlank
    @Size(max = 64)
    private String batchNo;
}
