package com.newzkl.platform.base.biz.ai.model.video;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 生成视频钱包概览
 *
 * <p>余额 + 各分辨率档单价; 视频按个计价, 一个任务产出一个视频</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiVideoWalletRes {

    /**
     * 营销金余额
     */
    private Money balance;

    /**
     * 720P 单条售价
     */
    private Money unitPrice720P;

    /**
     * 1080P 单条售价
     */
    private Money unitPrice1080P;
}
