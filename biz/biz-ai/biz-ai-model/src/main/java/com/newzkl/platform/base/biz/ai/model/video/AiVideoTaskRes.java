package com.newzkl.platform.base.biz.ai.model.video;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.biz.ai.model.task.*;

/**
 * 视频任务查询结果
 */
@Data
public class AiVideoTaskRes {
    /**
     * 平台任务号
     */
    private String taskNo;
    /**
     * 本地状态
     */
    private AiEnum.TaskStatus status;
    /**
     * 预扣费用
     */
    private Money cost;
    /**
     * 是否已经退款
     */
    private boolean refunded;
    /**
     * 用户说明
     */
    private String message;
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    /**
     * 我方视频与封面列表
     */
    private List<AiVideoResultDTO> results;
}
