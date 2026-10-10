package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.biz.ai.model.task.*;

/**
 * 视频任务创建结果
 */
@Data
public class AiVideoGenerateRes {
    /**
     * 平台任务号
     */
    private String taskNo;
    /**
     * 任务状态
     */
    private AiTaskStatus status;
    /**
     * 预扣金额
     */
    private Money cost;
    /**
     * 友好说明
     */
    private String message;
}
