package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.task.AiTaskStatus;
import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * AI 生图发起结果
 *
 * @param taskNo     本平台任务号
 * @param status     任务状态
 * @param statusName 状态展示名
 * @param cost       本次冻结消耗
 * @param balance    扣减后营销金余额
 * @param message    附加提示(失败原因等)
 */
public record AiImageGenerateRes(
        String taskNo,
        AiTaskStatus status,
        String statusName,
        Money cost,
        Money balance,
        String message) {
}
