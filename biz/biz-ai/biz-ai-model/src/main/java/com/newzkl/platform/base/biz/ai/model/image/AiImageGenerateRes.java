package com.newzkl.platform.base.biz.ai.model.image;

/**
 * AI 生图受理结果
 *
 * @author Reach
 */
public record AiImageGenerateRes(
        /** 业务幂等键(即任务关联的动账幂等键) */
        String bizNo,
        /** 是否受理成功 */
        Boolean accepted,
        /** 已预扣算力是否已返还(提交异常同步返还时为 true) */
        Boolean refunded,
        /** 受理后算力余额 */
        Integer balance,
        /** 结果说明 */
        String message) {
}
