package com.newzkl.platform.base.biz.ai.model.video;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.Data;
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
    private AiEnum.TaskStatus status;
    /**
     * 预扣算力
     */
    private Long cost;
    /**
     * 友好提示
     */
    private String message;
}
