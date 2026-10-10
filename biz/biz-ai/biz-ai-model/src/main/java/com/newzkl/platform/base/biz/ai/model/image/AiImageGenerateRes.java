package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.task.AiTaskStatus;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 生图发起结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageGenerateRes {

    /**
     * 本平台任务号
     */
    private String taskNo;

    /**
     * 任务状态
     */
    private AiTaskStatus status;

    /**
     * 状态展示名
     */
    private String statusName;

    /**
     * 本次冻结消耗
     */
    private Money cost;

    /**
     * 扣减后营销金余额
     */
    private Money balance;

    /**
     * 附加提示
     * @ext 失败原因等
     */
    private String message;
}
