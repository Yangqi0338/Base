package com.newzkl.platform.base.biz.ai.model.compute;

/**
 * 算力预扣命令
 *
 * @author Reach
 */
public record AiComputeDeductCmd(Long accountId, String bizNo, Integer compute, String remark) {
}
