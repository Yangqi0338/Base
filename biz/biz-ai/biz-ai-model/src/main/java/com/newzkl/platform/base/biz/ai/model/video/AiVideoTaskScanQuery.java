package com.newzkl.platform.base.biz.ai.model.video;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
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
    private List<AiEnum.TaskStatus> statuses;
    /**
     * 到期时间
     */
    private LocalDateTime dueTime;
    /**
     * 批次上限
     */
    private int limit;
}
