package com.newzkl.platform.base.biz.ai.model.compute;

/**
 * 算力返还命令
 *
 * @author Reach
 */
public record AiComputeRefundCmd(Long accountId, String bizNo, Integer compute, String remark) {
}
