package com.newzkl.platform.base.biz.ai.domain.calllog;

import com.newzkl.platform.base.biz.ai.model.task.AiTaskBizType;
import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * AI 调用日志上下文
 *
 * <p>一次任务调用中不随"尝试次数/结果"变化的部分; 由业务领域(生图/生视频)按任务装配,
 * 日志领域据此落流水, 避免业务侧手拼日志持久化模型</p>
 *
 * @param bizType        业务类型
 * @param accountId      账号 ID
 * @param taskNo         本平台任务号
 * @param scene          场景代码
 * @param sceneName      场景展示名(写入时快照, 日志域不识别具体场景字典)
 * @param model          模型/接口名
 * @param modelCost      模型成本(定价快照)
 * @param revenue        营收(定价快照)
 * @param quantity       计费张数
 * @param providerTaskId 供应商任务号
 * @param requestSummary 输入摘要
 */
public record AiTaskCallLogContext(
        AiTaskBizType bizType,
        Long accountId,
        String taskNo,
        String scene,
        String sceneName,
        String model,
        Money modelCost,
        Money revenue,
        Integer quantity,
        Long providerTaskId,
        String requestSummary) {
}
