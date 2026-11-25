package com.newzkl.platform.base.biz.ai.model.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 批量任务查询请求
 *
 * <p>图片与视频批次共用, 按批次号查询当前账号下的批次任务</p>
 */
@Data
public class AiBatchQueryReq {

    /**
     * 批次号
     */
    @NotBlank
    @Size(max = 64)
    private String batchNo;
}
