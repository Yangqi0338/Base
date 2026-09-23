package com.newzkl.platform.base.biz.ai.model.compute;

/**
 * 算力钱包展示出参
 *
 * @author Reach
 */
public record AiComputeWalletRes(
        /** 当前算力余额 */
        Integer balance,
        /** 生图单任务消耗算力 */
        Integer imageCost,
        /** 生视频单任务消耗算力 */
        Integer videoCost) {
}
