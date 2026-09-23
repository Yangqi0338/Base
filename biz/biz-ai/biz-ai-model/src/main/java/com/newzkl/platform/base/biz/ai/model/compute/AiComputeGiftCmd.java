package com.newzkl.platform.base.biz.ai.model.compute;

/**
 * 算力赠送命令
 *
 * @author Reach
 */
public record AiComputeGiftCmd(Long accountId, String bizNo, Integer compute, String remark) {
}
