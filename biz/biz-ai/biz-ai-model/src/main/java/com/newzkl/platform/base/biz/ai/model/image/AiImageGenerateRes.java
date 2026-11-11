package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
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
    private AiEnum.TaskStatus status;

    /**
     * 状态展示名
     */
    private String statusName;

    /**
     * 本次冻结消耗算力
     */
    private Long cost;

    /**
     * 扣减后算力余额
     */
    private Long balance;

    /**
     * 附加提示
     * @ext 失败原因等
     */
    private String message;
}
