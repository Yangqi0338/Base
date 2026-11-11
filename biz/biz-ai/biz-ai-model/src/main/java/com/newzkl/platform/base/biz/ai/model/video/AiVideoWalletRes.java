package com.newzkl.platform.base.biz.ai.model.video;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 生成视频钱包概览
 *
 * <p>算力余额 + 各分辨率档单价; 视频按个计价, 一个任务产出一个视频</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiVideoWalletRes {

    /**
     * 算力余额
     */
    private Long balance;

    /**
     * 720P 单条售价(算力)
     */
    private Long unitPrice720P;

    /**
     * 1080P 单条售价(算力)
     */
    private Long unitPrice1080P;
}
