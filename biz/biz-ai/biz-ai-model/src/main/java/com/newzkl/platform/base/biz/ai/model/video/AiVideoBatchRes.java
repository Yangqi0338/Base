package com.newzkl.platform.base.biz.ai.model.video;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.task.AiCreationRecordRes;
import lombok.Data;

import java.util.List;

/**
 * 视频批次查询结果
 *
 * <p>批次整体状态由子任务状态实时聚合, 不单独持久化</p>
 */
@Data
public class AiVideoBatchRes {

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 批次整体状态
     */
    private AiEnum.BatchStatus status;

    /**
     * 整体状态展示名
     */
    private String statusName;

    /**
     * 任务总数
     */
    private Integer totalCount;

    /**
     * 成功任务数
     */
    private Integer successCount;

    /**
     * 失败任务数
     */
    private Integer failedCount;

    /**
     * 处理中任务数
     * @ext 未进入成功或失败终态的任务
     */
    private Integer processingCount;

    /**
     * 批次内任务消耗合计
     * @ext 算力(个); 取各任务冻结消耗快照
     */
    private Long totalCost;

    /**
     * 逐任务创作记录
     * @ext 按任务主键升序
     */
    private List<AiCreationRecordRes> tasks;
}
