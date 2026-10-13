package com.newzkl.platform.base.biz.ai.model.calllog;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * AI 调用日志分页查询条件（运营侧）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AiTaskCallLogQuery extends PageQuery {

    /**
     * 业务类型
     */
    private AiEnum.TaskBizType bizType;

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 调用状态
     */
    private AiEnum.TaskCallLogStatus status;

    /**
     * 模型/接口名
     */
    private String model;

    /**
     * 调用场景代码
     */
    private String scene;

    /**
     * 调用时间起
     */
    private LocalDateTime beginTime;

    /**
     * 调用时间止
     */
    private LocalDateTime endTime;

    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }
}
