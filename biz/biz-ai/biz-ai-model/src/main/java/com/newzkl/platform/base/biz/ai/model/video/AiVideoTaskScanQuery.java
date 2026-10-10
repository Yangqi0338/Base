package com.newzkl.platform.base.biz.ai.model.video;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import com.newzkl.platform.base.biz.ai.model.task.*;

/**
 * 视频到期推进查询
 */
@Data
public class AiVideoTaskScanQuery {
    /**
     * 待扫描状态
     */
    private List<AiTaskStatus> statuses;
    /**
     * 到期时间
     */
    private LocalDateTime dueTime;
    /**
     * 批次上限
     */
    private int limit;
}
