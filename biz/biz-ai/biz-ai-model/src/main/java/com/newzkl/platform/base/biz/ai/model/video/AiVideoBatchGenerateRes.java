package com.newzkl.platform.base.biz.ai.model.video;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 视频批量生成结果
 *
 * <p>逐任务结果顺序与请求任务列表一致; 单个任务创建失败不影响其他任务</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiVideoBatchGenerateRes {

    /**
     * 批次号
     * @ext 本次批量请求下所有新建任务共享
     */
    private String batchNo;

    /**
     * 批次应付总消耗
     * @ext 算力(个); 按各任务当前定价汇总
     */
    private Long totalCost;

    /**
     * 逐任务创建结果
     */
    private List<AiVideoGenerateRes> tasks;
}
